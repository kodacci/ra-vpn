package pro.ra_tech.ra_vpn.server.tcp;

import io.micrometer.core.instrument.Counter;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import pro.ra_tech.ra_vpn.server.base.ServerContext;
import pro.ra_tech.ra_vpn.server.event.ServerEvent;

import static pro.ra_tech.ra_vpn.server.base.ServerConstants.TX_PACKETS_COUNTER_NAME;

public class TcpServerEventHandler extends ChannelInboundHandlerAdapter {
    private final Counter txPacketsCounter;

    public TcpServerEventHandler(ServerContext ctx) {
        txPacketsCounter = ctx.meterRegistry().counter(TX_PACKETS_COUNTER_NAME);
    }

    @Override
    public void userEventTriggered(ChannelHandlerContext ctx, Object event) {
        if (!(event instanceof ServerEvent serverEvent)) {
            return;
        }

        serverEvent.client().channel().writeAndFlush(serverEvent.packet());
        txPacketsCounter.increment();
    }
}
