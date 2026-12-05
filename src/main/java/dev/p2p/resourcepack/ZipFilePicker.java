package dev.p2p.resourcepack;

import java.nio.file.Path;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import org.lwjgl.sdl.SDLDialog;
import org.lwjgl.sdl.SDL_DialogFileCallback;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

/** Uses the file picker library supplied by the running game. */
public final class ZipFilePicker {
    private ZipFilePicker() {}

    public static boolean open(Minecraft minecraft, Consumer<Path> selected, Runnable failed) {
        try {
            return Sdl.open(minecraft, selected, failed);
        } catch (LinkageError unavailable) {
            return TinyFd.open(selected, failed);
        }
    }

    private static final class TinyFd {
        private static boolean open(Consumer<Path> selected, Runnable failed) {
            try (var stack = MemoryStack.stackPush()) {
                var filter = stack.pointers(stack.UTF8("*.zip"));
                String file = TinyFileDialogs.tinyfd_openFileDialog("Resource pack ZIP", "", filter, "ZIP files", false);
                if (file != null) selected.accept(Path.of(file));
                return true;
            } catch (LinkageError | RuntimeException unavailable) {
                failed.run();
                return false;
            }
        }
    }

    private static final class Sdl {
        private record Selection(Minecraft minecraft, Consumer<Path> selected, Runnable failed) {}
        private static volatile Selection pending;
        // One process-lifetime callback avoids freeing native callback memory while SDL is returning through it.
        private static final SDL_DialogFileCallback CALLBACK = SDL_DialogFileCallback.create((userdata, files, filter) -> {
            Selection selection = pending;
            if (selection == null) return;
            pending = null;
            String path = files == 0 || MemoryUtil.memGetAddress(files) == 0
                    ? null : MemoryUtil.memUTF8(MemoryUtil.memGetAddress(files));
            selection.minecraft().execute(() -> {
                if (files == 0) selection.failed().run();
                else if (path != null) selection.selected().accept(Path.of(path));
            });
        });

        private static boolean open(Minecraft minecraft, Consumer<Path> selected, Runnable failed) {
            if (pending != null) return false;
            pending = new Selection(minecraft, selected, failed);
            try {
                SDLDialog.SDL_ShowOpenFileDialog(CALLBACK, 0L, minecraft.getWindow().handle(), null, (String) null, false);
                return true;
            } catch (LinkageError e) {
                pending = null;
                throw e;
            } catch (RuntimeException e) {
                pending = null;
                failed.run();
                return false;
            }
        }
    }
}
