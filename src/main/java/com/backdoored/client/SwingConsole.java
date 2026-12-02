package com.backdoored.client;

import java.awt.BorderLayout;
import java.awt.GraphicsEnvironment;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import net.minecraft.client.Minecraft;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

public final class SwingConsole {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final ClientSettings settings;
    private boolean open;
    private String previousModules = "";
    private JFrame frame;
    private JTextArea chat;
    private JTextArea modules;

    SwingConsole(ClientSettings settings) {
        this.settings = settings;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || GraphicsEnvironment.isHeadless()) {
            return;
        }
        boolean enabled = settings.enabled(Module.SWING_GUI);
        if (open != enabled) {
            open = enabled;
            if (enabled) {
                previousModules = "";
                SwingUtilities.invokeLater(this::createWindow);
            } else {
                SwingUtilities.invokeLater(this::dispose);
            }
        }
        if (open) {
            StringBuilder active = new StringBuilder();
            for (Module module : Module.ALL) {
                if (settings.enabled(module)) {
                    active.append(module.label).append('\n');
                }
            }
            String list = active.toString();
            if (!previousModules.equals(list)) {
                previousModules = list;
                SwingUtilities.invokeLater(() -> {
                    if (modules != null) {
                        modules.setText(list);
                    }
                });
            }
        }
    }

    @SubscribeEvent
    public void chat(ClientChatReceivedEvent event) {
        if (!open || !settings.flag(Option.SWING_CHAT)) {
            return;
        }
        String text = event.getMessage().getUnformattedText();
        SwingUtilities.invokeLater(() -> {
            if (chat != null) {
                chat.append(text + "\n");
                chat.setCaretPosition(chat.getDocument().getLength());
            }
        });
    }

    private void createWindow() {
        if (frame != null) {
            return;
        }
        frame = new JFrame("SwingImpl");
        frame.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                mc.addScheduledTask(() -> {
                    if (settings.enabled(Module.SWING_GUI)) {
                        settings.toggle(Module.SWING_GUI);
                    }
                });
            }
        });
        JPanel left = new JPanel(new BorderLayout());
        chat = new JTextArea();
        chat.setEditable(false);
        chat.setLineWrap(true);
        modules = new JTextArea();
        modules.setEditable(false);
        JTextField input = new JTextField();
        input.addActionListener(event -> {
            String text = ChatModules.limit(input.getText().trim(), 256);
            input.setText("");
            mc.addScheduledTask(() -> {
                if (mc.player != null && !text.isEmpty()
                        && ClientCommandHandler.instance.executeCommand(mc.player, text) == 0) {
                    mc.player.sendChatMessage(text);
                }
            });
        });
        left.add(new JScrollPane(chat), BorderLayout.CENTER);
        left.add(input, BorderLayout.SOUTH);
        JSplitPane panes = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, new JScrollPane(modules));
        panes.setResizeWeight(0.7);
        frame.setContentPane(panes);
        frame.setSize(520, 360);
        frame.setVisible(true);
    }

    private void dispose() {
        if (frame != null) {
            frame.dispose();
            frame = null;
            chat = null;
            modules = null;
        }
    }
}
