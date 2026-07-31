package pro.ra_tech.ra_vpn.common.proto.payload;

import java.net.InetAddress;

public class ConnectAckPayload extends ConnectPayload {
    protected static final Parser<ConnectAckPayload> parser = new AckParser();

    protected static class AckParser extends Parser<ConnectAckPayload> {
        protected String name() { return "CONNECT_ACK"; }

        @Override
        protected ConnectAckPayload create(String id, InetAddress src, InetAddress dst) {
            return new ConnectAckPayload(id, src, dst);
        }
    }

    public static ConnectAckPayload fromBytes(byte[] bytes, int offset) {
        return parser.parse(bytes, offset);
    }

    public ConnectAckPayload(String clientId, InetAddress srcAddress, InetAddress dstAddress) {
        super(clientId, srcAddress, dstAddress);
    }
}
