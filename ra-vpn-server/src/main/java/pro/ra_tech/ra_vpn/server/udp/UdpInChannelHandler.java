package pro.ra_tech.ra_vpn.server.udp;

import io.micrometer.core.instrument.Counter;
import io.netty.buffer.ByteBuf;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.socket.DatagramPacket;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import lombok.val;
import pro.ra_tech.ra_vpn.common.crypto.PacketEncryptor;
import pro.ra_tech.ra_vpn.common.proto.VpnPacket;
import pro.ra_tech.ra_vpn.server.base.ServerContext;
import pro.ra_tech.ra_vpn.server.base.VpnPacketHandler;

import java.util.function.Function;

import static pro.ra_tech.ra_vpn.common.Constants.MAX_PACKET_SIZE;
import static pro.ra_tech.ra_vpn.server.base.ServerConstants.INBOUND_PROCESSING_ERRORS_COUNTER_NAME;
import static pro.ra_tech.ra_vpn.server.base.ServerConstants.TX_BYTES_COUNTER_NAME;

@Slf4j
@RequiredArgsConstructor
public class UdpInChannelHandler extends SimpleChannelInboundHandler<DatagramPacket> {
    private final PacketEncryptor encryptor;
    private final VpnPacketHandler handler;
    private final Counter rxBytesCounter;
    private final Counter txBytesCounter;
    private final Counter overflowPacketsCounter;
    private final Counter inboundProcessingErrorCounter;

    public UdpInChannelHandler(ServerContext ctx) {
        encryptor = ctx.encryptorSupplier().get();
        handler = new VpnPacketHandler(ctx);
        rxBytesCounter = ctx.meterRegistry().counter("rx.bytes");
        txBytesCounter = ctx.meterRegistry().counter(TX_BYTES_COUNTER_NAME);
        overflowPacketsCounter = ctx.meterRegistry().counter("overflow.packets");
        inboundProcessingErrorCounter = ctx.meterRegistry().counter(INBOUND_PROCESSING_ERRORS_COUNTER_NAME);
    }

    private void sendPacket(VpnPacket packet, Function<ByteBuf, DatagramPacket> datagramMapper, ChannelHandlerContext ctx) {
        val data = encryptor.encrypt(packet);
        val txBytes = data.readableBytes();
        ctx.writeAndFlush(datagramMapper.apply(data));
        packet.getPayload().release();
        txBytesCounter.increment(txBytes);
    }

    @Override
    public void channelRead0(ChannelHandlerContext ctx, DatagramPacket msg) {
        val size = msg.content().readableBytes();
        rxBytesCounter.increment(size);

        if (size > MAX_PACKET_SIZE) {
            overflowPacketsCounter.increment();
            log.warn(
                    "Received UDP packet from {} with too large size: {}",
                    msg.sender(),
                    size
            );

            return;
        }

        try {
            val packet = encryptor.decrypt(msg);
            handler.handle(
                    packet,
                    msg.sender(),
                    ctx.channel(),
                    res -> sendPacket(res, buf -> new DatagramPacket(buf, msg.sender()), ctx),
                    (data, client) -> sendPacket(
                            data,
                            buf -> new DatagramPacket(buf, client.realAddress()),
                            ctx
                    )
            );
        } catch (Exception ex) {
            log.error("Error handling packet from client:", ex);
        }
    }

    @Override
    public void channelReadComplete(ChannelHandlerContext ctx) {
        ctx.flush();
    }

    @Override
    public void exceptionCaught(ChannelHandlerContext ctx, Throwable cause) {
        inboundProcessingErrorCounter.increment();
        log.error("Exception caught while handling inbound packets: ", cause);
        ctx.flush();
    }
}
