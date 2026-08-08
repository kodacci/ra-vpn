package pro.ra_tech.ra_vpn.common.ip;

import io.netty.buffer.ByteBuf;
import lombok.val;

import java.net.InetAddress;
import java.net.UnknownHostException;

public record Ip4Address(
        int address
) {
    public static Ip4Address of(byte[] raw, int offset) {
        int address = raw[offset] & 0xFF;

        for (int i = 1; i < 4; ++i) {
            address <<= 8;
            address |= raw[offset + i] & 0xFF;
        }

        return new Ip4Address(address);
    }

    public static Ip4Address of(ByteBuf raw) {
        int address = raw.readByte() & 0xFF;

        for (int i = 1; i < 4; ++i) {
            address <<= 8;
            address |= raw.readByte() & 0xFF;
        }

        return new Ip4Address(address);
    }

    public InetAddress toInetAddress() throws UnknownHostException {
        val bytes = new byte[4];
        bytes[0] = (byte) (address >> 24 & 0xFF);
        bytes[1] = (byte) (address >> 16 & 0xFF);
        bytes[2] = (byte) (address >> 8  & 0xFF);
        bytes[3] = (byte) (address & 0xFF);

        return InetAddress.getByAddress(bytes);
    }

    @Override
    public String toString() {
        return (address >> 24 & 0xFF) + "." + (address >> 16 & 0xFF) + "." + (address >> 8 & 0xFF) + "." + (address & 0xFF);
    }
}
