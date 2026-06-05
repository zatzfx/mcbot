package me.creepermaxcz.mcbots;

import org.geysermc.mcprotocollib.network.Session;
import org.geysermc.mcprotocollib.network.event.session.*;
import org.geysermc.mcprotocollib.network.packet.Packet;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundPlayerChatPacket;
import org.geysermc.mcprotocollib.protocol.packet.ingame.clientbound.ClientboundSystemChatPacket;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.TranslatableComponent;

public class MainListener implements SessionListener {

    public MainListener(String nickname) {
        Log.info("MainListener registered for: " + nickname);
    }

    @Override
    public void packetReceived(Session session, Packet packet) {
        Component message = null;
        boolean chatPrintedOut = false;

        if (packet instanceof ClientboundPlayerChatPacket) {
            ClientboundPlayerChatPacket chatPacket = (ClientboundPlayerChatPacket) packet;

            // Get the sender name component
            Component senderComponent = chatPacket.getName();
            TextComponent sender = (senderComponent instanceof TextComponent)
                    ? (TextComponent) senderComponent : null;

            // Get the message content — may be null for /say commands
            Component unsignedContent = chatPacket.getUnsignedContent();
            if (unsignedContent != null) {
                message = unsignedContent;
                if (message instanceof TextComponent) {
                    Log.chat(Utils.getFullText(sender, (TextComponent) message, Main.coloredChat));
                    chatPrintedOut = true;
                }
            } else {
                // Fall back to plain content string
                String plainContent = chatPacket.getContent();
                if (plainContent != null && !plainContent.isEmpty()) {
                    String senderName = (sender != null) ? sender.content() : "";
                    if (!senderName.isEmpty()) {
                        Log.chat(senderName + " : " + plainContent);
                    } else {
                        Log.chat(plainContent);
                    }
                    chatPrintedOut = true;
                }
            }

        } else if (packet instanceof ClientboundSystemChatPacket) {
            message = ((ClientboundSystemChatPacket) packet).getContent();
        }

        if (!chatPrintedOut && message != null) {
            if (message instanceof TextComponent) {
                Log.chat(Utils.getFullText((TextComponent) message, Main.coloredChat));
            } else if (message instanceof TranslatableComponent) {
                Log.chat("[T]", Utils.translate((TranslatableComponent) message));
            }
        }
    }

    @Override
    public void packetSending(PacketSendingEvent event) {}

    @Override
    public void packetSent(Session session, Packet packet) {}

    @Override
    public void packetError(PacketErrorEvent event) {}

    @Override
    public void connected(ConnectedEvent event) {}

    @Override
    public void disconnecting(DisconnectingEvent event) {}

    @Override
    public void disconnected(DisconnectedEvent event) {}
}
