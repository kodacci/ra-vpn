package pro.ra_tech.ra_vpn.common.ip;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.PooledByteBufAllocator;
import lombok.val;

import java.net.InetAddress;
import java.net.UnknownHostException;

public record Ip4Address(
        ByteBuf address
) {
    public static Ip4Address of(byte[] raw, int offset) {
        val buf = PooledByteBufAllocator.DEFAULT.heapBuffer(4, 4);
        buf.writeBytes(raw, offset, 4);

        return new Ip4Address(buf);
    }

    public static Ip4Address of(ByteBuf raw) {
        val buf = PooledByteBufAllocator.DEFAULT.heapBuffer(4, 4);
        buf.writeBytes(raw, 4);

        return new Ip4Address(buf);
    }

    public InetAddress toInetAddress() throws UnknownHostException {
        val bytes = new byte[4];
        address.readBytes(bytes);
        address.resetReaderIndex();
        return InetAddress.getByAddress(bytes);
    }

    @Override
    public String toString() {
        return (address.getByte(0) & 0xff) + "." + (address.getByte(1) & 0xff) + "." + (address.getByte(2) & 0xff) + "." + (address.getByte(2) & 0xff);
    }

    @Override
    public int hashCode() {
        return address.hashCode();
    }

    @Override
    public boolean equals(Object other) {
        if (other == null) {
            return false;
        }

        if (other instanceof Ip4Address(ByteBuf right)) {
            return address.equals(right);
        }

        return false;
    }

    public void release() {
        address.release();
    }
}
