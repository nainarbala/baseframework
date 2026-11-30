package com.example.isw.labs.tcp;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Bonus — Netty TCP server and client.
 * <p>Why: Loopback-only text echo lab; TCP is a stream, so textline framing reconstructs newline-delimited messages. Not the IC Service hardware protocol.
 */
@Component
@Profile("tcp & !manager-only & !handler-only & !service-only")
public class TcpRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // Netty consumer listens only on loopback; newline framing plus sync=true enables request/reply.
        from("netty:tcp://127.0.0.1:{{lab.tcp.port}}?textline=true&sync=true&encoding=UTF-8")
            .routeId("lab-tcp-server").transform(simple("Simulator echo: ${body}"));
        // Netty producer opens a client connection and waits for the echo with bounded timeouts.
        from("direct:tcp-demo").routeId("lab-tcp-client")
            .to("netty:tcp://127.0.0.1:{{lab.tcp.port}}?textline=true&sync=true&encoding=UTF-8&connectTimeout=5000&requestTimeout=5000");
    }
}
