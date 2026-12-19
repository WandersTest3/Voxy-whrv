package me.wanderstest3.voxywhrv.client;

import me.wanderstest3.voxywhrv.WhrvConfig;
import me.wanderstest3.voxywhrv.WhrvEnv;
import me.wanderstest3.voxywhrv.WhrvNatives;
import me.wanderstest3.voxywhrv.WhrvStatus;
import me.wanderstest3.voxywhrv.WhrvStorage;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

public final class WhrvInfoScreen
extends Screen {
    private final Screen parent;

    public WhrvInfoScreen(Screen parent) {
        super((Component)Component.translatable((String)"voxywhrv.screen.title").withStyle(new ChatFormatting[]{ChatFormatting.BOLD, ChatFormatting.UNDERLINE}));
        this.parent = parent;
    }

    private static Component yesNo(boolean value) {
        return value ? Component.translatable((String)"voxywhrv.value.yes").withStyle(ChatFormatting.GREEN) : Component.translatable((String)"voxywhrv.value.no").withStyle(ChatFormatting.RED);
    }

    private static Component nativeState(String lib) {
        return switch (WhrvStatus.getNative(lib)) {
            case LOADED -> Component.translatable((String)"voxywhrv.value.loaded").withStyle(ChatFormatting.GREEN);
            case FAILED -> Component.translatable((String)"voxywhrv.value.failed").withStyle(ChatFormatting.RED);
            case MISSING -> Component.translatable((String)"voxywhrv.value.missing").withStyle(ChatFormatting.RED);
            case PENDING -> Component.translatable((String)"voxywhrv.value.pending").withStyle(ChatFormatting.YELLOW);
        };
    }

    private static MutableComponent line(String key, Component value) {
        return Component.translatable((String)key).append(": ").append(value).append("\n");
    }

    private static MutableComponent line(String key, String value) {
        return WhrvInfoScreen.line(key, (Component)Component.literal((String)(value == null || value.isEmpty() ? "-" : value)).withStyle(ChatFormatting.GRAY));
    }

    private Component buildText() {
        MutableComponent text = Component.empty();
        text.append((Component)WhrvInfoScreen.line("voxywhrv.info.platform", (Component)Component.translatable((String)(WhrvEnv.ANDROID ? "voxywhrv.value.android" : "voxywhrv.value.desktop")).withStyle(WhrvEnv.ANDROID ? ChatFormatting.GREEN : ChatFormatting.YELLOW)));
        text.append((Component)WhrvInfoScreen.line("voxywhrv.info.abi", WhrvEnv.ABI));
        if (WhrvEnv.ANDROID) {
            text.append((Component)WhrvInfoScreen.line("voxywhrv.info.natives_dir", WhrvNatives.abiDir() == null ? null : WhrvNatives.abiDir().toString()));
            text.append((Component)WhrvInfoScreen.line("voxywhrv.info.zstd", WhrvInfoScreen.nativeState("liblwjgl_zstd.so")));
            text.append((Component)WhrvInfoScreen.line("voxywhrv.info.lmdb", WhrvInfoScreen.nativeState("liblwjgl_lmdb.so")));
            text.append((Component)WhrvInfoScreen.line("voxywhrv.info.rocksdb", WhrvInfoScreen.nativeState("librocksdbjni.so")));
            text.append((Component)WhrvInfoScreen.line("voxywhrv.info.glsl", WhrvInfoScreen.nativeState("libwhrv_glsl.so")));
            text.append((Component)WhrvInfoScreen.line("voxywhrv.info.storage", WhrvStorage.describe()));
            text.append((Component)WhrvInfoScreen.line("voxywhrv.info.renderer", WhrvStatus.glRenderer));
            text.append((Component)WhrvInfoScreen.line("voxywhrv.info.gl_version", WhrvStatus.glVersion));
            text.append((Component)WhrvInfoScreen.line("voxywhrv.info.gl_bridge", Integer.toString(WhrvStatus.glPatched)));
            text.append((Component)WhrvInfoScreen.line("voxywhrv.info.compute", WhrvInfoScreen.yesNo(WhrvStatus.compute)));
            text.append((Component)WhrvInfoScreen.line("voxywhrv.info.indirect", WhrvInfoScreen.yesNo(WhrvStatus.indirectCount)));
            text.append((Component)WhrvInfoScreen.line("voxywhrv.info.gles", WhrvInfoScreen.yesNo(WhrvStatus.glesMode)));
            text.append((Component)WhrvInfoScreen.line("voxywhrv.info.shaders", WhrvStatus.shaderTranslated.get() + " / " + WhrvStatus.shaderFailures.get()));
            text.append((Component)WhrvInfoScreen.line("voxywhrv.info.draws", Integer.toString(WhrvStatus.lastDrawCount)));
            text.append((Component)WhrvInfoScreen.line("voxywhrv.info.voxy", (Component)(WhrvStatus.voxyChecked ? WhrvInfoScreen.yesNo(WhrvStatus.voxyAvailable) : Component.translatable((String)"voxywhrv.value.pending").withStyle(ChatFormatting.YELLOW))));
            text.append((Component)WhrvInfoScreen.line("voxywhrv.info.bridge_option", WhrvInfoScreen.yesNo(WhrvConfig.indirectCountBridge())));
            text.append((Component)WhrvInfoScreen.line("voxywhrv.info.dsa", WhrvInfoScreen.yesNo(WhrvStatus.dsaWorking)));
            if (!WhrvStatus.dsaWorking) {
                text.append("\n").append((Component)Component.translatable((String)"voxywhrv.hint.dsa").withStyle(ChatFormatting.GOLD));
            } else if (WhrvStatus.voxyChecked && !WhrvStatus.voxyAvailable) {
                text.append("\n").append((Component)Component.translatable((String)"voxywhrv.hint.renderer").withStyle(ChatFormatting.GOLD));
            } else if (WhrvStatus.voxyAvailable) {
                text.append("\n").append((Component)Component.translatable((String)"voxywhrv.hint.ready").withStyle(ChatFormatting.GREEN));
            }
        } else {
            text.append("\n").append((Component)Component.translatable((String)"voxywhrv.hint.desktop").withStyle(ChatFormatting.GRAY));
        }
        return text;
    }

    protected void init() {
        int textWidth = Math.min(this.width - 32, 360);
        MultiLineTextWidget body = new MultiLineTextWidget(0, 0, this.buildText(), this.font).setMaxWidth(textWidth);
        body.setX((this.width - body.getWidth()) / 2);
        body.setY(Math.max(32, (this.height - body.getHeight()) / 2 - 12));
        MultiLineTextWidget header = new MultiLineTextWidget(0, 12, this.title, this.font).setMaxWidth(this.width - 32);
        header.setX((this.width - header.getWidth()) / 2);
        this.addRenderableWidget(header);
        this.addRenderableWidget(body);
        this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose()).bounds(this.width / 2 - 100, this.height - 28, 200, 20).build());
    }

    public void onClose() {
        this.minecraft.setScreenAndShow(this.parent);
    }
}

