package pro.ra_tech.ra_vpn.common.crypto;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import lombok.val;
import pro.ra_tech.ra_vpn.common.proto.VpnPacket;

import static pro.ra_tech.ra_vpn.common.Constants.SIGNATURE;

public class DummyPacketEncryptor extends BaseEncryptor {
    @Override
    public ByteBuf encrypt(VpnPacket packet) {
        val dst = getBuffer();

        System.arraycopy(SIGNATURE, 0, dst, 0, SIGNATURE.length);
        dst[VERSION_OFFSET] = 0;
        dst[VERSION_OFFSET + 1] = 0;
        dst[TYPE_OFFSET] = packet.getType().getCode();

        val bytes = packet.getPayload().toBytes();
        System.arraycopy(bytes, 0, dst, PAYLOAD_OFFSET, bytes.length);

        return Unpooled.wrappedBuffer(dst, 0, PAYLOAD_OFFSET + bytes.length);
    }

    @Override
    public VpnPacket decrypt(byte[] data, int size) {
        return parseRawPacket(data);
    }

    @Override
    public VpnPacket decryptHeadless(byte[] data, int size) {
        return parseRawHeadless(data, size);
    }
}
