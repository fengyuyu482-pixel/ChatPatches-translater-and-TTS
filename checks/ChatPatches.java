package obro1961.chatpatches;

// Isolate the production JAR from Minecraft/Fabric bootstrap for the offline checks.
public final class ChatPatches {
    public static final org.slf4j.Logger LOGGER = org.slf4j.helpers.NOPLogger.NOP_LOGGER;
}
