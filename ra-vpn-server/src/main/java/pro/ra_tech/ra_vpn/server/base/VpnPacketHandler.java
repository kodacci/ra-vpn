package pro.ra_tech.ra_vpn.server.base;

import io.micrometer.core.instrument.Counter;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import pro.ra_tech.ra_vpn.common.proto.ConnectAckPacket;
import pro.ra_tech.ra_vpn.common.proto.ConnectPacket;
import pro.ra_tech.ra_vpn.common.proto.DisconnectPacket;
import pro.ra_tech.ra_vpn.common.proto.KeepAliveAckPacket;
import pro.ra_tech.ra_vpn.common.proto.VpnPacket;
import pro.ra_tech.ra_vpn.common.proto.payload.ConnectAckPayload;
import pro.ra_tech.ra_vpn.server.client.Client;

import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

import static pro.ra_tech.ra_vpn.server.base.ServerConstants.RX_PACKETS_COUNTER_NAME;
import static pro.ra_tech.ra_vpn.server.base.ServerConstants.TX_PACKETS_COUNTER_NAME;

@Slf4j
@RequiredArgsConstructor
public class VpnPacketHandler {
    private final ServerContext serverContext;
    private final Counter rxPacketCounter;
    private final Counter txPacketCounter;
    private final Counter internalPacketsCounter;

    public VpnPacketHandler(ServerContext serverContext) {
        this.serverContext = serverContext;
        rxPacketCounter = serverContext.meterRegistry().counter(
                RX_PACKETS_COUNTER_NAME
        );
        txPacketCounter = serverContext.meterRegistry().counter(
                TX_PACKETS_COUNTER_NAME
        );
        internalPacketsCounter = serverContext.meterRegistry().counter(
                "internal.packets"
        );
    }

    private void onClientConnect(
            Consumer<VpnPacket> responseConsumer,
            ConnectPacket packet,
            InetSocketAddress sender,
            Channel channel
    ) {
        val id = packet.getPayload().clientId();
        val client = serverContext.clientManager().registerClient(id, sender, channel);

        log.info(
                "Client {}:{} connected with id {} virtual IP {}",
                sender.getHostString(),
                sender.getPort(),
                client.id(),
                client.virtualIp()
        );

        responseConsumer.accept(new ConnectAckPacket(
                new ConnectAckPayload(
                        id,
                        serverContext.serverVirtualIp(),
                        client.virtualIp()
                )
        ));
        txPacketCounter.increment();
    }

    private void onClientKeepAliveAck(KeepAliveAckPacket packet) {
        log.debug("Got keep alive ack from {}", packet.getPayload().srcAddress());
        val client = serverContext.clientManager().getClient(packet.getPayload().srcAddress());
        if (client == null) {
            log.warn("Keep alive ack from unknown client: {}", packet);
            return;
        }

        log.debug("Keep alive from client {}", client);
        client.lastSeen(Instant.now());
    }

    private void onDataTransfer(VpnPacket packet, BiConsumer<VpnPacket, Client> internalPacketConsumer) {
        try {
            val dstAddr = packet.getPayload().dstAddress();
            if (!serverContext.serverVirtualIp().equals(dstAddr) && serverContext.subnetInfo().isInRange(dstAddr.getHostAddress())) {
                val client = serverContext.clientManager().getClient(dstAddr);
                if (client != null) {
                    internalPacketConsumer.accept(packet, client);
                    internalPacketsCounter.increment();
                    return;
                }
            }

            serverContext.tun().write(packet.getPayload().toByteBuf().nioBuffer());
        } catch (Exception ex) {
            log.error("Error writing to tun device", ex);
        }
    }

    private void onDisconnect(DisconnectPacket packet) {
        val client = serverContext.clientManager().getClient(packet.getPayload().srcAddress());
        if (client != null) {
            log.info("Disconnecting client {}", client);
            serverContext.clientManager().forget(client);

            return;
        }

        log.warn("Disconnect packet received from unknown client {}", packet.getPayload().srcAddress());
    }

    public void handle(
            VpnPacket packet,
            InetSocketAddress sender,
            Channel channel,
            Consumer<VpnPacket> responseHandler,
            BiConsumer<VpnPacket, Client> internalPacketHandler
    ) {
        try {
            rxPacketCounter.increment();

            val clientHost = sender.getHostString();
            val clientPort = sender.getPort();

            switch (packet.getType()) {
                case CONNECT:
                    onClientConnect(responseHandler, (ConnectPacket) packet, sender, channel);
                    return;
                case KEEP_ALIVE_ACK:
                    onClientKeepAliveAck((KeepAliveAckPacket) packet);
                    return;
                case DISCONNECT:
                    log.info("Client {}:{} disconnected", clientHost, clientPort);
                    onDisconnect((DisconnectPacket) packet);
                    return;
                case DATA_TRANSFER:
                    onDataTransfer(packet, internalPacketHandler);
                    return;
                default:
                    log.warn("Unexpected packet from {}:{}", clientHost, clientPort);
            }
        } finally {
            packet.getPayload().release();
        }

    }
}
