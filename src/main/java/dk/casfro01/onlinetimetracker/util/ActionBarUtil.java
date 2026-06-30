package dk.casfro01.onlinetimetracker.util;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;

public class ActionBarUtil {

    private static final String NMS_VERSION;

    static {
        NMS_VERSION = Bukkit.getServer().getClass().getPackage().getName().split("\\.")[3];
    }

    public static void sendActionBar(Player player, String message) {
        try {
            String pkg = "net.minecraft.server." + NMS_VERSION;

            Class<?> chatSerializerClass = Class.forName(pkg + ".IChatBaseComponent$ChatSerializer");
            Class<?> chatBaseComponentClass = Class.forName(pkg + ".IChatBaseComponent");
            Class<?> packetClass = Class.forName(pkg + ".PacketPlayOutChat");
            Class<?> packetBaseClass = Class.forName(pkg + ".Packet");

            String safe = message
                .replace("\\", "\\\\")
                .replace("\"", "\\\"");

            Object component = chatSerializerClass
                .getMethod("a", String.class)
                .invoke(null, "{\"text\":\"" + safe + "\"}");

            Constructor<?> ctor = packetClass.getConstructor(chatBaseComponentClass, byte.class);
            Object packet = ctor.newInstance(component, (byte) 2);

            Object craftPlayer = player.getClass().getMethod("getHandle").invoke(player);
            Field connField = craftPlayer.getClass().getField("playerConnection");
            Object connection = connField.get(craftPlayer);

            Method sendPacket = connection.getClass().getMethod("sendPacket", packetBaseClass);
            sendPacket.invoke(connection, packet);
        } catch (Exception e) {
            // Fallback
            player.sendMessage(message);
        }
    }
}
