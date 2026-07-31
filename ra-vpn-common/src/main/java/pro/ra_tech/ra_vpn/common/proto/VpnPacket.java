package pro.ra_tech.ra_vpn.common.proto;

import pro.ra_tech.ra_vpn.common.proto.payload.VpnPacketPayload;

public interface VpnPacket {
    VpnPacketType getType();
    VpnPacketPayload getPayload();
}
