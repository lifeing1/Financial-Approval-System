package com.approval.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * 启动成功后的控制台美化输出
 */
@Component
public class StartupBanner implements ApplicationRunner {

    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final String CYAN = "\u001B[36m";
    private static final String BLUE = "\u001B[34m";
    private static final String GREEN = "\u001B[32m";
    private static final String YELLOW = "\u001B[33m";
    private static final String GRAY = "\u001B[90m";

    private static final int LINE_WIDTH = 54;

    private final Environment environment;

    public StartupBanner(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void run(ApplicationArguments args) {
        String port = environment.getProperty("server.port", "8080");
        String contextPath = environment.getProperty("server.servlet.context-path", "");
        if (contextPath.endsWith("/")) {
            contextPath = contextPath.substring(0, contextPath.length() - 1);
        }
        String baseUrl = "http://localhost:" + port + contextPath;
        String profile = Arrays.stream(environment.getActiveProfiles())
                .collect(Collectors.joining(", "));
        if (profile.isEmpty()) {
            profile = "default";
        }
        long seconds = ManagementFactory.getRuntimeMXBean().getUptime() / 1000;

        System.out.println();
        System.out.println(color(BOLD + CYAN,
                "    ___   _____   ___     "));
        System.out.println(color(BOLD + CYAN,
                "   / _ \\ / ____| / _ \\    "));
        System.out.println(color(BOLD + CYAN,
                "  | | | | (___  | | | |   "));
        System.out.println(color(BOLD + CYAN,
                "  | | | |\\___ \\ | | | |   "));
        System.out.println(color(BOLD + CYAN,
                "  | |_| |____) || |_| |   "));
        System.out.println(color(BOLD + CYAN,
                "   \\___/|_____/  \\___/    "));
        System.out.println();
        System.out.println(color(BOLD + BLUE, "  AO 审批系统  ") + color(GRAY, "v1.0.0"));
        System.out.println(color(GRAY, "  " + repeat("─", LINE_WIDTH)));
        System.out.println(line("服务状态", color(BOLD + GREEN, "● 启动成功")));
        System.out.println(line("本地访问", color(YELLOW, baseUrl)));
        System.out.println(line("接口文档", color(YELLOW, baseUrl + "/doc.html")));
        System.out.println(line("当前环境", profile));
        System.out.println(line("启动耗时", seconds + " s"));
        System.out.println(color(GRAY, "  " + repeat("─", LINE_WIDTH)));
        System.out.println(color(GRAY, "  日志级别：INFO   |   按 Ctrl+C 停止服务"));
        System.out.println();
    }

    /**
     * 生成一行带对齐的输出（中文按两个字符宽度计算）
     */
    private String line(String label, String value) {
        String content = "  " + label + " : " + value;
        int padding = LINE_WIDTH - displayWidth(content);
        return content + repeat(" ", Math.max(padding, 1));
    }

    private int displayWidth(String text) {
        int width = 0;
        for (char c : text.toCharArray()) {
            width += isFullWidth(c) ? 2 : 1;
        }
        return width;
    }

    private boolean isFullWidth(char c) {
        return c >= 0x1100
                && (c <= 0x115F || c == 0x2329 || c == 0x232A
                || (c >= 0x2E80 && c <= 0xA4CF && c != 0x303F)
                || (c >= 0xAC00 && c <= 0xD7A3)
                || (c >= 0xF900 && c <= 0xFAFF)
                || (c >= 0xFE10 && c <= 0xFE19)
                || (c >= 0xFE30 && c <= 0xFE6F)
                || (c >= 0xFF00 && c <= 0xFF60)
                || (c >= 0xFFE0 && c <= 0xFFE6));
    }

    private String repeat(String text, int count) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < count; i++) {
            builder.append(text);
        }
        return builder.toString();
    }

    private String color(String code, String text) {
        return code + text + RESET;
    }
}
