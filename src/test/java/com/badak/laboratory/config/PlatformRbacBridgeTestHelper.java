package com.badak.laboratory.config;

import java.lang.reflect.Field;

public class PlatformRbacBridgeTestHelper {
    public static boolean isAllowed(String roleName, String pageUrl) {
        return PlatformRbacBridge.isRoleAllowedPage(roleName, pageUrl);
    }

    public static String[][] getAdminMenus() {
        try {
            Field f = PlatformRbacBridge.class.getDeclaredField("ADMIN_MENUS");
            f.setAccessible(true);
            return (String[][]) f.get(null);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
