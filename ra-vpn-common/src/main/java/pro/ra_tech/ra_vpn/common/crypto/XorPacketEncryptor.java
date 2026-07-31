package pro.ra_tech.ra_vpn.common.crypto;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import lombok.val;
import pro.ra_tech.ra_vpn.common.proto.VpnPacket;

import static pro.ra_tech.ra_vpn.common.Constants.SIGNATURE;

public class XorPacketEncryptor extends BaseEncryptor {
    private static final byte XOR_KEY = (byte) 0xff;

    @Override
    public ByteBuf encrypt(VpnPacket packet) {
        val dst = getBuffer();
        System.arraycopy(SIGNATURE, 0, dst, 0, SIGNATURE.length);

        val src = packet.getPayload().toByteBuf();
        dst[VERSION_OFFSET] = XOR_KEY;
        dst[VERSION_OFFSET + 1] = (byte) (1 ^ XOR_KEY);
        dst[TYPE_OFFSET] = (byte) (packet.getType().getCode() ^ XOR_KEY);

        val srcLength = src.readableBytes();
        for (int i = PAYLOAD_OFFSET; src.readableBytes() > 0; ++i) {
            dst[i] = (byte) (src.readByte() ^ XOR_KEY);
        }

        return Unpooled.wrappedBuffer(dst, 0, PAYLOAD_OFFSET + srcLength);
    }

    @Override
    public VpnPacket decrypt(byte[] data, int size) {
        for (int i = VERSION_OFFSET; i < size; ++i) {
            data[i] = (byte) (data[i] ^ XOR_KEY);
        }

        return parseRawPacket(data, size);
    }

    @Override
    public VpnPacket decryptHeadless(byte[] data, int size) {
        for (int i = 0; i < size; ++i) {
            data[i] = (byte) (data[i] ^ XOR_KEY);
        }

        return parseRawHeadless(data, size);
    }
}
