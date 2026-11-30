package com.example.isw.labs.filetransfer;

import org.apache.camel.builder.RouteBuilder;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Topic 19 — SFTP file transfer.
 * <p>Why: Optional disposable SFTP server receives a synthetic report. Uses property-based URI; demo host-key settings must not be copied to production.
 */
@Component
@Profile("external & !manager-only & !handler-only & !service-only & !route-test")
public class SftpRoutes extends RouteBuilder {
    @Override
    public void configure() {
        // Set a predictable filename for the disposable report.
        from("direct:sftp-demo").routeId("lab-sftp")
            .setHeader("CamelFileName", constant("lab-report.txt"))
            // Resolve remote address from config; no actual LIS connection.
            .to("{{lab.sftp.uri}}");
    }
}
