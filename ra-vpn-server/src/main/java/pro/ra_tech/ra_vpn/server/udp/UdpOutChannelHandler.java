package pro.ra_tech.ra_vpn.server.udp;

import io.micrometer.core.instrument.Counter;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.socket.DatagramPacket;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import pro.ra_tech.ra_vpn.common.crypto.PacketEncryptor;
import pro.ra_tech.ra_vpn.server.base.ServerContext;
import pro.ra_tech.ra_vpn.server.event.ServerEvent;

import static pro.ra_tech.ra_vpn.server.base.ServerConstants.TX_BYTES_COUNTER_NAME;
import static pro.ra_tech.ra_vpn.server.base.ServerConstants.TX_PACKETS_COUNTER_NAME;

@Slf4j
public class UdpOutChannelHandler extends ChannelInboundHandlerAdapter {
    private final PacketEncryptor encryptor;
    private final Counter txPacketsCounter;
    private final Counter txBytesCounter;

    public UdpOutChannelHandler(ServerContext ctx) {
      encryptor = ctx.encryptorSupplier().get();
      txPacketsCounter = ctx.meterRegistry().counter(TX_PACKETS_COUNTER_NAME);
      txBytesCounter = ctx.meterRegistry().counter(TX_BYTES_COUNTER_NAME);
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object event) {
        val serverEvent = (ServerEvent) event;

        val data = encryptor.encrypt(serverEvent.packet());
        val txSize = data.readableBytes();
        ctx.writeAndFlush(new DatagramPacket(
                data,
                serverEvent.client().realAddress()
        ));
        serverEvent.packet().getPayload().release();
        txPacketsCounter.increment();
        txBytesCounter.increment(txSize);
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        log.error("Exception caught while handling outbound vpn packets: ", cause);
        ctx.flush();
    }
}
