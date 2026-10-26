package com.chickenhub.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.net.InetAddress;
import java.net.UnknownHostException;

/**
 * Logs a clear, professional startup banner and access links when the application is ready.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StartupListener implements ApplicationListener<ApplicationReadyEvent> {

    private final Environment env;

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        String protocol = "http";
        if (env.getProperty("server.ssl.key-store") != null) {
            protocol = "https";
        }
        String serverPort = env.getProperty("server.port", "8080");
        String contextPath = env.getProperty("server.servlet.context-path", "");
        String hostAddress = "localhost";
        try {
            hostAddress = InetAddress.getLocalHost().getHostAddress();
        } catch (UnknownHostException e) {
            log.warn("The host name could not be determined, using `localhost` as fallback");
        }

        String activeProfiles = env.getActiveProfiles().length == 0 ? "default" : String.join(", ", env.getActiveProfiles());

        System.out.println("\n" +
                "=========================================================================================\n" +
                "   ____ _     _      _              _   _       _       ____ ____  ____  \n" +
                "  / ___| |__ (_) ___| | _____ _ __ | | | |_   _| |__   | __ )___ \\| __ ) \n" +
                " | |   | '_ \\| |/ __| |/ / _ \\ '_ \\| |_| | | | | '_ \\  |  _ \\ __) |  _ \\ \n" +
                " | |___| | | | | (__|   <  __/ | | |  _  | |_| | |_) | | |_) / __/| |_) |\n" +
                "  \\____|_| |_|_|\\___|_|\\_\\___|_| |_|_| |_|\\__,_|_.__/  |____/_____|____/ \n" +
                "                                                                         \n" +
                "       CHICKENHUB B2B SUPPLY CHAIN MANAGEMENT SYSTEM - MODULAR MONOLITH  \n" +
                "=========================================================================================\n" +
                "  Ứng dụng đã khởi động THÀNH CÔNG và sẵn sàng phục vụ!\n" +
                "\n" +
                "  - Môi trường (Profile): " + activeProfiles + "\n" +
                "  - Local Access:         " + protocol + "://localhost:" + serverPort + contextPath + "\n" +
                "  - Network Access:       " + protocol + "://" + hostAddress + ":" + serverPort + contextPath + "\n" +
                "  - Swagger UI:           " + protocol + "://localhost:" + serverPort + contextPath + "/swagger-ui/index.html\n" +
                "  - OpenAPI Docs:         " + protocol + "://localhost:" + serverPort + contextPath + "/v3/api-docs\n" +
                "\n" +
                "  [Tài khoản Test mặc định - Mật khẩu chung: Password123!]\n" +
                "  * Quản trị viên (ADMIN):          admin@chickenhub.vn\n" +
                "  * Điều phối trung tâm (COORD):    coordinator@chickenhub.vn\n" +
                "  * Nhân viên Bếp (KITCHEN_STAFF):  kitchen@chickenhub.vn\n" +
                "  * Nhân viên Cửa hàng (STORE_STAFF): store@chickenhub.vn (Cửa hàng: FS-01)\n" +
                "=========================================================================================\n");
    }
}
