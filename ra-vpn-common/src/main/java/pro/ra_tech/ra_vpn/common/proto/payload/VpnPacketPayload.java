package pro.ra_tech.ra_vpn.common.proto.payload;

import io.netty.buffer.ByteBuf;

import java.net.InetAddress;

public interface VpnPacketPayload {
    byte[] toBytes();
    ByteBuf toByteBuf();
    InetAddress srcAddress();
    InetAddress dstAddress();
    default void release() {}
}
