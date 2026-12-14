package mchorse.bbs_fsp.devtest;

import mchorse.bbs_fsp.BbsFspMod;
import mchorse.bbs_fsp.canvas.CanvasClip;
import mchorse.bbs_fsp.canvas.CanvasComposition;
import mchorse.bbs_fsp.canvas.CanvasFrameData;
import mchorse.bbs_fsp.canvas.CanvasLayerData;
import mchorse.bbs_fsp.canvas.CanvasViewportMath;
import mchorse.bbs_fsp.canvas.brush.CanvasBrushPattern;
import mchorse.bbs_fsp.canvas.brush.CanvasBrushSet;
import mchorse.bbs_fsp.canvas.brush.CanvasBrushShape;
import mchorse.bbs_fsp.devtest.mixin.MouseInvoker;
import mchorse.bbs_fsp.curve.FspCurves;
import mchorse.bbs_fsp.graffiti.GraffitiEffects;
import mchorse.bbs_fsp.graffiti.GraffitiForm;
import mchorse.bbs_fsp.mixin.client.UIReplayListAccessor;
import mchorse.bbs_fsp.reference.ReferenceForm;
import mchorse.bbs_fsp.reference.ReferenceMedia;
import mchorse.bbs_fsp.reference.ReferenceVisibility;
import mchorse.bbs_fsp.reference.References;
import mchorse.bbs_fsp.render.ReferenceFormRenderer;
import mchorse.bbs_fsp.graffiti.GraffitiPicture;
import mchorse.bbs_fsp.render.GraffitiFormRenderer;
import mchorse.bbs_fsp.render.GraffitiScene;
import mchorse.bbs_fsp.ui.graffiti.GraffitiSession;
import mchorse.bbs_fsp.ui.graffiti.UIGraffitiFrames;
import mchorse.bbs_fsp.ui.graffiti.UIGraffitiEditor;
import mchorse.bbs_fsp.render.CanvasPlayback;
import mchorse.bbs_fsp.ui.CanvasEyedropper;
import mchorse.bbs_fsp.ui.CanvasViewportController;
import mchorse.bbs_fsp.ui.UICanvasBrushEditor;
import mchorse.bbs_fsp.ui.UICanvasClip;
import mchorse.bbs_fsp.ui.UICanvasColorHistory;
import mchorse.bbs_mod.BBSMod;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.BBSSettings;
import mchorse.bbs_mod.camera.clips.overwrite.IdleClip;
import mchorse.bbs_mod.camera.data.Position;
import mchorse.bbs_mod.camera.clips.misc.CurveClip;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.entities.IEntity;
import mchorse.bbs_mod.forms.renderers.FormRenderType;
import mchorse.bbs_mod.forms.renderers.FormRenderingContext;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.forms.FormUtilsClient;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.Films;
import mchorse.bbs_mod.ui.dashboard.UIDashboard;
import mchorse.bbs_mod.ui.ContentType;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.framework.UIScreen;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.UIScrollView;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIIcon;
import mchorse.bbs_mod.ui.onboarding.TourChapter;
import mchorse.bbs_mod.ui.onboarding.Tours;
import mchorse.bbs_mod.ui.utils.Area;
import mchorse.bbs_mod.ui.utils.ScrollDirection;
import mchorse.bbs_mod.ui.utils.icons.Icons;
import mchorse.bbs_mod.utils.keyframes.Keyframe;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.network.ServerAddress;
import net.minecraft.client.network.ServerInfo;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.client.util.Window;
import net.minecraft.text.Text;
import org.joml.Vector3d;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * In-game checks for Minecraft 1.20.4, which has no client game tests: creates a world, opens
 * the film editor on a canvas clip and walks through painting, the brush editor and the screen
 * eyedropper. Mouse events go straight to the game's own handlers, so the real cursor is never
 * moved. Every result is logged with an "[in-game check]" prefix and the client quits at the end.
 */
public final class CanvasDevTest implements ClientModInitializer
{
    private static final int WIDTH = 48;
    private static final int HEIGHT = 27;
    private static final int RED = 0xFFFF0000;
    private static final int BLUE = 0xFF0000FF;
    private static final int GREEN = 0xFF00FF00;

    private final Deque<Step> steps = new ArrayDeque<>();
    private int delay;
    private int waited;
    private CanvasClip clip;
    private Replay replay;
    private Replay reference;
    private Vector3d flightStart;
    private Object received;
    private double[] cursor = {0, 0};
    private int expected;

    private record Step(String name, Predicate<MinecraftClient> action, int after)
    {}

    @Override
    public void onInitializeClient()
    {
        /* The checks run with the sound off: nobody listens to them. */
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STARTED.register((client) ->
            client.options.getSoundVolumeOption(net.minecraft.sound.SoundCategory.MASTER).setValue(0D));

        String server = System.getProperty("bbs_fsp.devtest.server");

        if (server == null)
        {
            this.plan();
        }
        else
        {
            this.planServer(server);
        }

        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    /**
     * Against a dedicated server started with runDevserver -PserverCheckHost: join, paint and save
     * a full-size canvas film through BBS's network repository, leave, join again and load it
     * back over the network. The server checks its own copy after the second leave.
     */
    private void planServer(String address)
    {
        String id = "bbs_fsp_client_film";
        int width = CanvasClip.DEFAULT_WIDTH;
        int height = CanvasClip.DEFAULT_HEIGHT;

        this.step("title screen", 20, CanvasDevTest::titleScreen);
        this.run("join " + address, 0, (client) -> join(client, address));
        this.step("joined", 100, (client) -> client.world != null && client.player != null && client.currentScreen == null);
        this.run("open the film editor", 60, (client) -> this.clip = openEditor(id, width, height));
        this.run("pencil brush", 0, (client) ->
        {
            CanvasBrushSet brushes = CanvasViewportController.brushes();

            brushes.setPattern(CanvasBrushPattern.PENCIL);
            brushes.getBrush().size = 2;
            brushes.setEraser(false);
            brushes.setPrimary(RED);
            brushes.touch();
            CanvasViewportController.selectLayer("foreground");
        });
        this.drag(new int[][] {{20, 20}, {90, 40}});
        this.run("save to the server", 60, (client) ->
        {
            require(near(layer(this.clip, "foreground"), width, height, 90, 40, RED), "painted while connected to a dedicated server");

            for (CanvasFrameData frame : this.clip.frames.getFrames())
            {
                layer(frame, "behind_structures").pixels[width * height - 1] = 0xFFFF00FF;
            }

            BBSModClient.getDashboard().getPanel(UIFilmPanel.class).forceSave();
        });
        this.screenshot("bbs_fsp_10_server_editor");
        this.run("leave", 0, (client) -> leave(client));
        this.step("left", 40, (client) -> client.world == null);
        this.run("join again", 0, (client) -> join(client, address));
        this.step("joined again", 60, (client) -> client.world != null && client.player != null);
        this.run("load the film over the network", 0, (client) -> ContentType.FILMS.getRepository().load(id, (data) -> this.received = data));
        this.step("film received", 0, (client) -> this.received != null);
        this.run("film from the server", 0, (client) ->
        {
            require(this.received instanceof Film, "the film came back from the server after reconnecting");

            Film film = (Film) this.received;

            require(film.camera.get().size() == 1 && film.camera.get().get(0) instanceof CanvasClip, "the film from the server still has its canvas clip");

            CanvasClip loaded = (CanvasClip) film.camera.get().get(0);
            List<CanvasFrameData> frames = loaded.frames.getFrames();

            require(loaded.width.get() == width && loaded.height.get() == height, "the canvas size came back");
            require(near(layer(loaded, "foreground"), width, height, 90, 40, RED), "the painting came back from the server");
            require(layer(frames.get(frames.size() - 1), "behind_structures").pixels[width * height - 1] == 0xFFFF00FF,
                "every frame came back from the server");
        });
        this.run("leave again", 40, (client) -> leave(client));
        this.run("done", 0, (client) ->
        {
            BbsFspMod.LOGGER.info("[in-game check] all checks passed");
            client.scheduleStop();
        });
    }

    /** The title screen; a fresh game first asks about accessibility (a new run folder does), which the checks skip. */
    private static boolean titleScreen(MinecraftClient client)
    {
        if (client.currentScreen != null && client.currentScreen.getClass().getSimpleName().equals("AccessibilityOnboardingScreen"))
        {
            client.setScreen(new TitleScreen());
        }

        return client.currentScreen instanceof TitleScreen;
    }

    private static void join(MinecraftClient client, String address)
    {
        /* Shared by 1.20.1 and 1.20.4: 1.20.2 moved the connect screen and gave server info a type in
         * place of its "local" flag, so the devtest looks up whichever this game has. */
        try
        {
            ServerInfo info;

            try
            {
                Class<?> type = Class.forName("net.minecraft.client.network.ServerInfo$ServerType");
                @SuppressWarnings({"unchecked", "rawtypes"})
                Object other = Enum.valueOf((Class) type, "OTHER");

                info = ServerInfo.class.getConstructor(String.class, String.class, type).newInstance("BBS FSP checks", address, other);
            }
            catch (ClassNotFoundException e)
            {
                info = ServerInfo.class.getConstructor(String.class, String.class, boolean.class).newInstance("BBS FSP checks", address, false);
            }

            Class<?> screen;

            try
            {
                screen = Class.forName("net.minecraft.client.gui.screen.multiplayer.ConnectScreen");
            }
            catch (ClassNotFoundException e)
            {
                screen = Class.forName("net.minecraft.client.gui.screen.ConnectScreen");
            }

            screen.getMethod("connect", Screen.class, MinecraftClient.class, ServerAddress.class, ServerInfo.class, boolean.class)
                .invoke(null, new TitleScreen(), client, ServerAddress.parse(address), info, false);
        }
        catch (ReflectiveOperationException e)
        {
            throw new AssertionError("could not join " + address, e);
        }
    }

    private static void leave(MinecraftClient client)
    {
        client.setScreen(null);

        if (client.world != null)
        {
            client.world.disconnect();
        }

        client.disconnect(new TitleScreen());
    }

    private void tick(MinecraftClient client)
    {
        if (this.steps.isEmpty())
        {
            return;
        }

        if (this.delay > 0)
        {
            this.delay -= 1;

            return;
        }

        Step step = this.steps.peekFirst();

        try
        {
            if (step.action().test(client))
            {
                this.steps.removeFirst();
                this.delay = step.after();
                this.waited = 0;
            }
            else if (++this.waited > 2400)
            {
                throw new AssertionError("timed out waiting for: " + step.name());
            }
        }
        catch (Throwable e)
        {
            BbsFspMod.LOGGER.error("[in-game check] FAILED at \"" + step.name() + "\"", e);
            this.steps.clear();
            client.scheduleStop();
        }
    }

    private void step(String name, int after, Predicate<MinecraftClient> action)
    {
        this.steps.addLast(new Step(name, action, after));
    }

    private void run(String name, int after, java.util.function.Consumer<MinecraftClient> action)
    {
        this.step(name, after, (client) ->
        {
            action.accept(client);

            return true;
        });
    }

    private void plan()
    {
        this.step("title screen", 20, CanvasDevTest::titleScreen);
        this.run("open world creation", 40, (client) -> CreateWorldScreen.create(client, client.currentScreen));
        this.step("create the world", 0, (client) -> pressButton(client.currentScreen, "selectWorld.create"));
        this.step("world loaded", 200, (client) -> client.world != null && client.player != null && client.currentScreen == null);

        this.run("registration", 0, (client) -> require(
            BBSMod.getFactoryCameraClips().getTypeClass(BbsFspMod.CANVAS_LINK) == CanvasClip.class,
            "the canvas clip is registered in the BBS camera clip factory"));
        this.bbmodels();
        this.graffiti();
        this.references();
        this.glowPaint();
        this.curves();
        this.run("open the film editor", 60, (client) -> this.clip = openEditor("bbs_fsp_devtest", WIDTH, HEIGHT));
        this.run("editor is shown", 2, (client) ->
        {
            require(client.currentScreen instanceof UIScreen, "the BBS dashboard is open");
            require(find(UICanvasClip.class) != null, "the canvas clip panel is shown");
            require(find(UICanvasBrushEditor.class) != null, "the brush editor is shown");
        });
        this.screenshot("bbs_fsp_01_editor");

        this.run("pencil brush", 0, (client) ->
        {
            CanvasBrushSet brushes = CanvasViewportController.brushes();

            brushes.setPattern(CanvasBrushPattern.PENCIL);
            brushes.getBrush().size = 1;
            brushes.getBrush().shape = CanvasBrushShape.SQUARE;
            brushes.setEraser(false);
            brushes.setPrimary(RED);
            brushes.touch();
            CanvasViewportController.selectLayer("foreground");
        });
        this.drag(new int[][] {{6, 6}, {20, 12}, {30, 12}});
        this.run("pencil result", 5, (client) ->
        {
            CanvasLayerData layer = layer(this.clip, "foreground");

            require(!CanvasViewportController.isDrawing(), "the stroke ends when the button is released");
            require(near(layer, 6, 6, RED), "pencil painted its first cell");
            require(near(layer, 20, 12, RED), "pencil reached the second point");
            require(near(layer, 30, 12, RED), "pencil reached the last point");
            require(count(layer, RED) >= 25, "pencil left no gaps between the points");
        });
        this.screenshot("bbs_fsp_02_pencil");

        this.run("marker brush", 0, (client) ->
        {
            CanvasBrushSet brushes = CanvasViewportController.brushes();

            brushes.setPattern(CanvasBrushPattern.MARKER);
            brushes.getBrush().size = 3;
            brushes.getBrush().shape = CanvasBrushShape.SQUARE;
            brushes.getBrush().softness = 0F;
            brushes.getBrush().flow = 0.5F;
            brushes.setPrimary(BLUE);
            brushes.touch();
        });
        this.drag(new int[][] {{8, 20}, {40, 20}, {8, 20}, {40, 20}});
        this.run("marker result", 5, (client) ->
        {
            int pixel = layer(this.clip, "foreground").pixels[20 * WIDTH + 24];
            int alpha = pixel >>> 24;

            require((pixel & 0x00FFFFFF) == 0x0000FF, "marker painted blue, got " + Integer.toHexString(pixel));
            require(alpha >= 120 && alpha <= 135, "marker stays at half opacity over repeated passes, got alpha " + alpha);
        });
        this.screenshot("bbs_fsp_03_marker");

        this.run("reveal the gradient button", 2, (client) -> this.cursor = reveal(client, editorIcon(2, Icons.FADING)));
        this.click();
        this.run("gradient selected", 0, (client) -> require(
            CanvasViewportController.brushes().getPattern() == CanvasBrushPattern.GRADIENT,
            "clicking the gradient button selects the gradient pattern"));
        this.run("reveal the circle button", 2, (client) -> this.cursor = reveal(client, editorIcon(6, Icons.CIRCLE)));
        this.click();
        this.run("circle selected", 5, (client) -> require(
            CanvasViewportController.brushes().getBrush().shape == CanvasBrushShape.CIRCLE,
            "clicking the circle button gives the gradient brush a round shape"));
        this.screenshot("bbs_fsp_04_brush_editor");
        this.run("back to pencil", 0, (client) ->
        {
            CanvasViewportController.brushes().setPattern(CanvasBrushPattern.PENCIL);
            CanvasViewportController.setColor(GREEN);
        });

        this.run("reveal the eyedropper", 2, (client) -> this.cursor = reveal(client, eyedropperButton()));
        this.click();
        this.run("eyedropper armed", 0, (client) -> require(CanvasEyedropper.isArmed(), "the eyedropper button arms the eyedropper"));
        this.run("hover the red line", 10, (client) -> this.move(client, cellToMenu(client, this.clip, 30, 12)));
        this.screenshot("bbs_fsp_05_eyedropper_armed");
        this.click();
        this.run("canvas pick result", 0, (client) ->
        {
            int color = CanvasViewportController.getColor();

            require(!CanvasEyedropper.isArmed(), "the eyedropper puts itself away after a pick");
            require((color & 0x00FFFFFF) == 0xFF0000, "the eyedropper took red from the film preview, got " + Integer.toHexString(color));
            require((color >>> 24) == 0xFF, "a screen pick keeps the paint alpha");
        });

        this.run("reveal the eyedropper again", 2, (client) -> this.cursor = reveal(client, eyedropperButton()));
        this.click();
        this.run("eyedropper armed again", 0, (client) -> require(CanvasEyedropper.isArmed(), "the eyedropper button arms the eyedropper again"));
        this.run("reveal the swatches", 10, (client) -> reveal(client, find(UICanvasColorHistory.class)));
        this.run("hover the yellow swatch", 10, (client) ->
        {
            UICanvasColorHistory history = find(UICanvasColorHistory.class);
            Area area = history.area;
            int size = Math.min(20, Math.max(3, area.w / 10));

            this.move(client, toMenu(area.x + 5 * size + size / 2D, area.y + 24 + size / 2D, history));
            BbsFspMod.LOGGER.info("[in-game check] swatch area {} at menu {},{} of {}x{}", area, this.cursor[0], this.cursor[1],
                client.getWindow().getScaledWidth(), client.getWindow().getScaledHeight());
        });
        this.screenshot("bbs_fsp_06_eyedropper_interface");
        this.click();
        this.run("interface pick result", 0, (client) ->
        {
            int color = CanvasViewportController.getColor();

            require((color & 0x00FFFFFF) == 0xFFFF00, "the eyedropper took the yellow swatch from the panel, got " + Integer.toHexString(color));
        });

        this.run("reset colour", 0, (client) -> CanvasViewportController.setColor(GREEN));
        this.run("reveal the eyedropper for cancel", 2, (client) -> this.cursor = reveal(client, eyedropperButton()));
        this.click();
        this.click();
        this.run("second press cancels", 0, (client) ->
        {
            require(!CanvasEyedropper.isArmed(), "a second press on the button puts the eyedropper away");
            require(CanvasViewportController.getColor() == GREEN, "putting the eyedropper away picks nothing");
        });
        this.click();
        this.run("press Escape", 3, (client) ->
        {
            long window = client.getWindow().getHandle();

            CanvasDevInput.run(() ->
            {
                client.keyboard.onKey(window, GLFW.GLFW_KEY_ESCAPE, 0, GLFW.GLFW_PRESS, 0);
                client.keyboard.onKey(window, GLFW.GLFW_KEY_ESCAPE, 0, GLFW.GLFW_RELEASE, 0);
            });
        });
        this.run("Escape result", 0, (client) ->
        {
            require(!CanvasEyedropper.isArmed(), "Escape puts the eyedropper away");
            require(client.currentScreen instanceof UIScreen, "Escape on the eyedropper keeps the editor open");
            require(CanvasViewportController.getColor() == GREEN, "Escape picks nothing");
        });

        this.run("hover the marker with Alt", 5, (client) ->
        {
            this.expected = layer(this.clip, "foreground").pixels[20 * WIDTH + 24];
            this.move(client, cellToMenu(client, this.clip, 24, 20));
            CanvasDevInput.setAlt(true);
        });
        this.screenshot("bbs_fsp_07_alt_pick");
        this.run("Alt+click", 3, (client) ->
        {
            client.currentScreen.mouseClicked(this.cursor[0], this.cursor[1], 0);
            client.currentScreen.mouseReleased(this.cursor[0], this.cursor[1], 0);
            CanvasDevInput.setAlt(false);
        });
        this.run("Alt+click result", 0, (client) ->
        {
            int color = CanvasViewportController.getColor();

            require(color == this.expected, "Alt+click took the canvas colour with its alpha: expected "
                + Integer.toHexString(this.expected) + ", got " + Integer.toHexString(color));
            require(!CanvasViewportController.isDrawing(), "Alt+click does not start a stroke");
        });

        this.run("render bands", 10, (client) ->
        {
            fill(layer(this.clip, "behind_entities"), 36, 40, 2, 25, 0xFF00FFFF);
            fill(layer(this.clip, "behind_structures"), 41, 45, 2, 25, 0xFFFF00FF);
            this.move(client, new double[] {2, 2});
        });
        this.screenshot("bbs_fsp_08_bands");

        this.run("play the film in the world", 10, (client) ->
        {
            Film film = BBSModClient.getDashboard().getPanel(UIFilmPanel.class).getData();
            List<CanvasFrameData> frames = this.clip.frames.getFrames();

            frames.subList(1, frames.size()).clear();
            client.setScreen(null);
            Films.playFilm(film, false);
        });
        this.run("playback picked up", 2, (client) ->
        {
            List<CanvasComposition.Sample> samples = CanvasPlayback.samples();

            require(BBSModClient.getFilms().getControllers().size() == 1, "the film plays in the world");
            require(samples.size() == 1 && samples.get(0).clip() == this.clip, "the playing film's canvas is picked up for rendering");
            require(near(layer(samples.get(0).frame(), "foreground"), 30, 12, RED), "the played frame carries the painting");
        });
        this.screenshot("bbs_fsp_09_playback");
        this.run("stop the film", 5, (client) -> Films.stopFilm("bbs_fsp_devtest"));
        this.run("playback stopped", 0, (client) -> require(CanvasPlayback.samples().isEmpty(), "nothing is drawn once the film stops"));
        this.run("done", 0, (client) ->
        {
            BbsFspMod.LOGGER.info("[in-game check] all checks passed");
            client.scheduleStop();
        });
    }

    /**
     * The graffiti form: registered, rendered in a film, painted through the pixel art editor
     * over the scene with plain and glowing paint, then in the flat view; settings reaching the
     * copy the film draws, frames added after the current one and walked with the keys and the
     * ruler, and the camera flying with F.
     */
    private void graffiti()
    {
        this.run("graffiti registration", 0, (client) ->
        {
            require(BBSMod.getForms().create(BbsFspMod.GRAFFITI_LINK) instanceof GraffitiForm, "the graffiti form is registered");
            require(FormUtilsClient.getRenderer(new GraffitiForm()) instanceof GraffitiFormRenderer, "the graffiti has its renderer");
        });
        this.run("open the graffiti film", 60, (client) -> this.replay = openGraffitiFilm(client));
        this.run("graffiti on screen", 0, (client) -> require(GraffitiScene.get(GraffitiForm.PIXEL_ART) != null,
            "the selected graffiti is found on screen"));
        this.screenshot("bbs_fsp_graffiti_01_selected");
        this.run("open the graffiti editor", 10, (client) ->
        {
            UIFilmPanel panel = BBSModClient.getDashboard().getPanel(UIFilmPanel.class);
            CanvasBrushSet brushes = CanvasViewportController.brushes();

            UIGraffitiEditor.open(BBSModClient.getDashboard().context, GraffitiSession.ofReplay(panel, this.replay));
            brushes.setPattern(CanvasBrushPattern.PENCIL);
            brushes.getBrush().size = 1;
            brushes.setEraser(false);
            brushes.setPrimary(RED);
            brushes.touch();
        });
        this.graffitiDrag(new float[][] {{0.2F, 0.5F}, {0.4F, 0.5F}, {0.6F, 0.5F}, {0.8F, 0.5F}});
        this.run("graffiti stroke", 2, (client) ->
        {
            GraffitiSession session = UIGraffitiEditor.getCurrent().getSession();

            require(session.getFrames().size() == 1, "the first stroke made a pixel art keyframe");
            require(count(session.getPicture().layers.get(0), RED) > 10, "the stroke in the scene painted the graffiti");
        });
        this.run("glowing paint", 0, (client) ->
        {
            for (UIIcon icon : UIGraffitiEditor.getCurrent().getChildren(UIIcon.class))
            {
                if (icon.getIcon() == Icons.SUN)
                {
                    icon.clickItself();

                    break;
                }
            }

            CanvasViewportController.setColor(GREEN);
        });
        this.graffitiDrag(new float[][] {{0.5F, 0.2F}, {0.5F, 0.4F}, {0.5F, 0.6F}, {0.5F, 0.8F}});
        this.run("glowing stroke", 2, (client) ->
        {
            GraffitiPicture picture = UIGraffitiEditor.getCurrent().getSession().getPicture();
            CanvasLayerData glow = picture.layers.stream().filter((layer) -> layer.glow).findFirst().orElse(null);

            require(glow != null && count(glow, GREEN) > 10, "glowing paint went into a glowing layer");
        });
        this.screenshot("bbs_fsp_graffiti_02_glow");
        this.run("paint effects", 0, (client) -> UIGraffitiEditor.setPaintEffects(GraffitiEffects.DEFAULT.withBlur(3F)));
        this.graffitiDrag(new float[][] {{0.3F, 0.3F}, {0.45F, 0.3F}, {0.6F, 0.3F}, {0.75F, 0.3F}});
        this.run("stroke with paint effects", 2, (client) ->
        {
            GraffitiPicture picture = UIGraffitiEditor.getCurrent().getSession().getPicture();
            long blurred = picture.layers.stream().filter((layer) -> layer.effects != null && layer.effects.blur() == 3F && count(layer, GREEN) > 5).count();
            long before = picture.layers.stream().filter((layer) -> layer.glow && layer.effects == null && count(layer, GREEN) > 10).count();

            require(blurred == 1, "a stroke after the paint effects changed went to a layer of its own with them");
            require(before == 1, "the glowing paint painted before keeps following the graffiti's effects");
            UIGraffitiEditor.setPaintEffects(null);
        });
        this.screenshot("bbs_fsp_graffiti_02b_paint_effects");
        this.run("flat view", 5, (client) -> pressKey(client, GLFW.GLFW_KEY_V));
        this.run("flat view shown", 0, (client) -> require(UIGraffitiEditor.getCurrent().isFlat(), "V switches to the flat view"));
        this.screenshot("bbs_fsp_graffiti_03_flat");
        this.run("graffiti settings", 0, (client) ->
        {
            GraffitiSession session = UIGraffitiEditor.getCurrent().getSession();
            GraffitiForm live = session.getLiveForm();

            require(live != null && live != session.getForm(), "the film draws its own copy of the graffiti");
            session.setSetting((form) -> form.blur, 2F);
            require(live.blur.get() == 2F && session.getForm().blur.get() == 2F, "a setting reaches the copy the film draws at once");
            session.setSetting((form) -> form.blur, 0F);
        });
        this.run("new frame", 3, (client) -> pressKey(client, GLFW.GLFW_KEY_N));
        this.run("new frame added", 0, (client) ->
        {
            GraffitiSession session = UIGraffitiEditor.getCurrent().getSession();
            List<Keyframe<GraffitiPicture>> frames = session.getFrames();

            require(frames.size() == 2 && frames.get(1).getTick() == 2F, "N on a frame adds the next one a frame length later");
            require(session.getTick() == 2 && session.getCurrentFrame() == frames.get(1), "the cursor goes to the new frame");
            require(session.getPicture().isEmpty() && !session.getPreviousPicture().isEmpty(), "the new frame starts empty");
        });
        this.run("scene view", 5, (client) -> pressKey(client, GLFW.GLFW_KEY_V));
        this.graffitiDrag(new float[][] {{0.2F, 0.2F}, {0.4F, 0.4F}, {0.6F, 0.6F}, {0.8F, 0.8F}});
        this.run("second frame painted", 0, (client) -> require(!UIGraffitiEditor.getCurrent().getSession().getPicture().isEmpty(),
            "the second frame was painted"));
        this.screenshot("bbs_fsp_graffiti_04_second_frame");
        this.run("previous frame", 3, (client) -> pressKey(client, GLFW.GLFW_KEY_COMMA));
        this.run("first frame again", 0, (client) ->
        {
            GraffitiSession session = UIGraffitiEditor.getCurrent().getSession();

            require(session.getTick() == 0 && session.getCurrentFrame() == session.getFrames().get(0), "comma goes to the previous frame");
        });
        this.run("frame in the middle", 3, (client) -> pressKey(client, GLFW.GLFW_KEY_N));
        this.run("frames moved along", 0, (client) ->
        {
            GraffitiSession session = UIGraffitiEditor.getCurrent().getSession();
            List<Keyframe<GraffitiPicture>> frames = session.getFrames();

            require(frames.size() == 3 && frames.get(1).getTick() == 2F && frames.get(2).getTick() == 4F,
                "a frame added in the middle moves the next ones along");
            require(session.getPicture().isEmpty() && !frames.get(2).getValue().isEmpty(), "the painted frame moved, the new one is empty");
        });
        this.run("next frame", 3, (client) -> pressKey(client, GLFW.GLFW_KEY_PERIOD));
        this.run("copy of the frame", 0, (client) ->
        {
            GraffitiSession session = UIGraffitiEditor.getCurrent().getSession();

            require(session.getTick() == 4, "period goes to the next frame");
            session.addFrame(true, 2);

            List<Keyframe<GraffitiPicture>> frames = session.getFrames();

            require(frames.size() == 4 && frames.get(3).getTick() == 6F && session.getTick() == 6, "a copy of the frame goes after it");
        });
        this.run("tick forward", 3, (client) -> pressKey(client, GLFW.GLFW_KEY_RIGHT));
        this.run("tick forward done", 0, (client) -> require(UIGraffitiEditor.getCurrent().getSession().getTick() == 7, "the right arrow steps a tick forward"));
        this.run("tick back", 3, (client) -> pressKey(client, GLFW.GLFW_KEY_LEFT));
        this.run("tick back done", 0, (client) -> require(UIGraffitiEditor.getCurrent().getSession().getTick() == 6, "the left arrow steps a tick back"));
        this.run("move to the ruler", 2, (client) ->
        {
            float[] point = UIGraffitiEditor.getCurrent().getChildren(UIGraffitiFrames.class).get(0).rulerPoint(1);

            this.move(client, new double[] {point[0], point[1]});
        });
        this.run("press on the ruler", 2, (client) -> client.currentScreen.mouseClicked(this.cursor[0], this.cursor[1], 0));
        this.run("release on the ruler", 2, (client) -> client.currentScreen.mouseReleased(this.cursor[0], this.cursor[1], 0));
        this.run("ruler moved the cursor", 0, (client) ->
        {
            GraffitiSession session = UIGraffitiEditor.getCurrent().getSession();

            require(session.getTick() == 1 && session.getCurrentFrame() == session.getFrames().get(0), "a click on the ruler moves the cursor");
        });
        this.screenshot("bbs_fsp_graffiti_05_timeline");
        this.run("start the flight", 3, (client) ->
        {
            UIFilmPanel panel = BBSModClient.getDashboard().getPanel(UIFilmPanel.class);

            BBSSettings.editorFlightFreeLook.set(true);
            this.flightStart = new Vector3d(panel.getCamera().position);
            pressKey(client, GLFW.GLFW_KEY_F);
        });
        this.run("flying", 0, (client) ->
        {
            UIFilmPanel panel = BBSModClient.getDashboard().getPanel(UIFilmPanel.class);

            require(panel.isFlying(), "F starts the flight");
            require(!panel.dashboard.orbitUI.isFreeLook(), "the flight leaves the pointer to the editor");
            require(UIGraffitiEditor.isOpen() && !UIGraffitiEditor.getCurrent().isFlat(), "the editor stays in the scene while flying");
        });
        this.run("fly forward", 10, (client) -> keyEvent(client, GLFW.GLFW_KEY_W, GLFW.GLFW_PRESS));
        this.run("stop flying forward", 5, (client) -> keyEvent(client, GLFW.GLFW_KEY_W, GLFW.GLFW_RELEASE));
        this.screenshot("bbs_fsp_graffiti_06_flight");
        this.run("flew forward", 0, (client) -> require(
            BBSModClient.getDashboard().getPanel(UIFilmPanel.class).getCamera().position.distance(this.flightStart) > 0.5D,
            "W flies the camera forward"));
        this.run("stop the flight", 3, (client) -> pressKey(client, GLFW.GLFW_KEY_F));
        this.run("landed", 0, (client) ->
        {
            require(!BBSModClient.getDashboard().getPanel(UIFilmPanel.class).isFlying(), "F again stops the flight");
            BBSSettings.editorFlightFreeLook.set(false);
        });
        this.run("close the graffiti editor", 5, (client) -> pressKey(client, GLFW.GLFW_KEY_ESCAPE));
        this.run("graffiti editor closed", 0, (client) ->
        {
            require(!UIGraffitiEditor.isOpen(), "Escape closes the editor");
            require(client.currentScreen instanceof UIScreen, "the dashboard stays open");
        });
        this.screenshot("bbs_fsp_graffiti_07_closed");
        this.run("graffiti glow pass", 0, (client) -> CanvasViewportController.setColor(RED));
    }

    /**
     * References: registered, added to the film from a file of the reference folder, seen while
     * the replays are edited and hidden in the camera editor. The curve clip's sky and weather
     * and the reference menu are mixins: their targets are loaded here so a broken injection fails
     * the check instead of a later screen.
     */
    private void references()
    {
        this.run("reference registration", 0, (client) ->
        {
            require(BBSMod.getForms().create(BbsFspMod.REFERENCE_LINK) instanceof ReferenceForm, "the reference form is registered");
            require(FormUtilsClient.getRenderer(new ReferenceForm()) instanceof ReferenceFormRenderer, "the reference has its renderer");
            require(ReferenceMedia.folder().isDirectory(), "the reference folder is made in the assets");
            require(CurveClip.isColorChannelId(FspCurves.SKY_COLOR) && !CurveClip.isColorChannelId(FspCurves.STORM),
                "the sky colours are colour channels of the curve clip");
            require(net.minecraft.client.render.WorldRenderer.class.getName() != null && net.minecraft.client.render.BackgroundRenderer.class.getName() != null
                && net.minecraft.client.world.ClientWorld.class.getName() != null && net.minecraft.world.World.class.getName() != null
                && mchorse.bbs_mod.ui.film.replays.UIReplaysEditor.class.getName() != null, "the sky, weather and menu mixins apply");
            require(BBSModClient.getDashboard().getPanel(UIFilmPanel.class).replayEditor.replaysList.replays instanceof UIReplayListAccessor,
                "the replay list takes new references");

            try
            {
                java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(32, 16, java.awt.image.BufferedImage.TYPE_INT_ARGB);

                for (int x = 0; x < 32; x++)
                {
                    for (int y = 0; y < 16; y++)
                    {
                        image.setRGB(x, y, x < 16 ? 0xFFFF00FF : 0xFF00FFFF);
                    }
                }

                javax.imageio.ImageIO.write(image, "png", new java.io.File(ReferenceMedia.folder(), "bbs_fsp_devtest.png"));
            }
            catch (java.io.IOException e)
            {
                throw new IllegalStateException("could not write the test reference", e);
            }

            require(ReferenceMedia.list().stream().anyMatch((link) -> link.path.endsWith("bbs_fsp_devtest.png")), "the reference folder lists its pictures");
        });
        this.run("add a reference", 10, (client) ->
        {
            Vector3d position = new Vector3d(client.player.getX() + 1.5D, client.player.getY() + 2D, client.player.getZ() - 3D);

            this.reference = References.create(position, 0F, Link.assets("reference/bbs_fsp_devtest.png"));
            require(this.reference != null && this.reference.form.get() instanceof ReferenceForm, "a reference was added to the film");
        });
        this.run("reference shown", 0, (client) ->
        {
            UIFilmPanel panel = BBSModClient.getDashboard().getPanel(UIFilmPanel.class);

            require(panel.replayEditor.getReplay() == this.reference, "the new reference is selected");
            require(ReferenceVisibility.isVisible(this.referenceContext(panel)), "a reference shows while the replays are edited");
        });
        this.screenshot("bbs_fsp_reference_01_scene");
        this.run("camera editor", 5, (client) ->
        {
            UIFilmPanel panel = BBSModClient.getDashboard().getPanel(UIFilmPanel.class);

            panel.showPanel(panel.cameraEditor);
        });
        this.run("reference hidden", 0, (client) -> require(
            !ReferenceVisibility.isVisible(this.referenceContext(BBSModClient.getDashboard().getPanel(UIFilmPanel.class))),
            "a reference is hidden in the camera editor"));
        this.screenshot("bbs_fsp_reference_02_camera_editor");
        this.run("back to the replays", 5, (client) ->
        {
            UIFilmPanel panel = BBSModClient.getDashboard().getPanel(UIFilmPanel.class);

            panel.showPanel(panel.replayEditor);
        });
    }

    private void curves()
    {
        this.run("curve weather", 40, (client) ->
        {
            skipOnboarding();

            UIDashboard dashboard = BBSModClient.getDashboard();

            UIScreen.open(dashboard);

            UIFilmPanel panel = dashboard.getPanel(UIFilmPanel.class);
            Film film = new Film();
            IdleClip camera = new IdleClip();
            CurveClip curve = new CurveClip();

            dashboard.setPanel(panel);
            film.setId("bbs_fsp_curve_devtest");
            camera.duration.set(200);
            camera.position.set(new Position((float) client.player.getX(), (float) client.player.getY() + 2F, (float) client.player.getZ(), 0F, -10F));
            curve.duration.set(200);
            curve.layer.set(1);
            curve.channels.addChannel(FspCurves.SNOW).insert(0, 1D);
            curve.channels.addChannel(FspCurves.FOG).insert(0, 0.6D);
            curve.channels.addChannel(FspCurves.SUN_ROTATION_X).insert(0, 30D);
            film.camera.addClip(camera);
            film.camera.addClip(curve);

            panel.fill(film);
            panel.showPanel(panel.cameraEditor);
            panel.setCursor(0);
        });
        this.run("curve values", 5, (client) ->
        {
            require(FspCurves.snows(), "the curve clip makes it snow");
            require(FspCurves.fogDensity() > 0F, "the curve clip thickens the fog");
            require(Math.abs(FspCurves.sunRotationX() - 30F) < 0.01F, "the curve clip tilts the sun");
            require(client.world.getRainGradient(1F) > 0.5F, "the world sees the curve clip's weather");
        });
        this.screenshot("bbs_fsp_curve_snow_fog");
        this.run("close the curve film", 5, (client) -> client.setScreen(null));
    }

    /** BBS's own Steve, copied out of its jar into a model folder of the test's own. */
    private static String glowModel()
    {
        String id = "bbs_fsp_glow_steve";
        java.io.File folder = BBSMod.getAssetsPath("models/" + id);

        folder.mkdirs();

        for (String name : new String[] {"steve.bbs.json", "steve.png", "config.json"})
        {
            /* through a BBS class: on NeoForge each mod is its own module and only sees its own resources */
            try (java.io.InputStream in = BBSMod.class.getResourceAsStream("/assets/bbs/assets/models/player/steve/" + name))
            {
                require(in != null, "BBS's jar has the Steve model's " + name);
                java.nio.file.Files.copy(in, new java.io.File(folder, name).toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            catch (java.io.IOException e)
            {
                throw new IllegalStateException("could not copy " + name, e);
            }
        }

        require(BBSModClient.getModels().loadModel(id) != null, "the test model loads");

        return id;
    }

    private void glowPaint()
    {
        Link texture = Link.assets("textures/bbs_fsp_glow_devtest.png");

        this.run("glow paint", 0, (client) ->
        {
            for (Class<?> type : new Class<?>[] {
                mchorse.bbs_mod.ui.dashboard.textures.layers.UILayerElement.class,
                mchorse.bbs_mod.ui.dashboard.textures.layers.UILayersPanel.class,
                mchorse.bbs_mod.ui.dashboard.textures.UITextureEditor.class,
                mchorse.bbs_mod.forms.renderers.ModelFormRenderer.class})
            {
                require(java.util.Arrays.stream(type.getDeclaredMethods()).anyMatch((m) -> m.getName().contains("bbsFsp$")),
                    "the glow paint mixin applies to " + type.getSimpleName());
            }

            mchorse.bbs_mod.ui.dashboard.textures.data.Document document = new mchorse.bbs_mod.ui.dashboard.textures.data.Document(texture);
            mchorse.bbs_mod.utils.resources.Pixels base = mchorse.bbs_mod.utils.resources.Pixels.fromSize(64, 64);
            mchorse.bbs_mod.utils.resources.Pixels glow = mchorse.bbs_mod.utils.resources.Pixels.fromSize(64, 64);
            mchorse.bbs_mod.utils.resources.Pixels cover = mchorse.bbs_mod.utils.resources.Pixels.fromSize(64, 64);
            mchorse.bbs_mod.utils.colors.Color color = new mchorse.bbs_mod.utils.colors.Color();

            for (int x = 0; x < 64; x++)
            {
                for (int y = 0; y < 64; y++)
                {
                    base.setColor(x, y, color.set(0.35F, 0.3F, 0.3F, 1F));
                    glow.setColor(x, y, (x / 4 + y / 4) % 2 == 0 ? color.set(0.1F, 1F, 0.3F, 1F) : color.set(0F, 0F, 0F, 0F));
                    cover.setColor(x, y, x < 8 ? color.set(0.2F, 0.2F, 0.8F, 1F) : color.set(0F, 0F, 0F, 0F));
                }
            }

            base.rewindBuffer();
            glow.rewindBuffer();
            cover.rewindBuffer();

            mchorse.bbs_mod.ui.dashboard.textures.data.TextureLayer glowLayer = new mchorse.bbs_mod.ui.dashboard.textures.data.TextureLayer("Glow", glow);

            document.width = 64;
            document.height = 64;
            document.layers.add(new mchorse.bbs_mod.ui.dashboard.textures.data.TextureLayer("Base", base));
            document.layers.add(glowLayer);
            document.layers.add(new mchorse.bbs_mod.ui.dashboard.textures.data.TextureLayer("Cover", cover));
            require(!mchorse.bbs_fsp.paint.GlowPaint.hasGlow(document), "a plain document doesn't glow");
            mchorse.bbs_fsp.paint.GlowPaint.setGlow(glowLayer, true);
            require(mchorse.bbs_fsp.paint.GlowPaint.isGlow(glowLayer) && glowLayer.name.endsWith("Glow"), "a layer turns glowing by its name");

            mchorse.bbs_mod.utils.resources.Pixels flat = mchorse.bbs_fsp.paint.GlowPaint.flattenGlow(document);

            require(flat.getColor(8, 0).a > 0.99F && flat.getColor(8, 0).g > 0.99F, "glowing paint is kept where nothing covers it");
            require(flat.getColor(0, 0).a < 0.01F, "glowing paint is taken out under a plain layer above it");
            require(flat.getColor(12, 0).a < 0.01F && flat.getColor(44, 40).a < 0.01F, "unpainted pixels don't glow");
            flat.delete();

            java.io.File file = BBSMod.getAssetsPath(texture.path);
            java.io.File glowFile = BBSMod.getAssetsPath("textures/bbs_fsp_glow_devtest_glow.png");

            file.getParentFile().mkdirs();

            try
            {
                mchorse.bbs_mod.utils.resources.Pixels all = document.flatten();

                mchorse.bbs_mod.utils.PNGEncoder.writeToFile(all, file);
                all.delete();
            }
            catch (java.io.IOException e)
            {
                throw new IllegalStateException("could not write the test texture", e);
            }

            mchorse.bbs_fsp.paint.GlowPaint.save(texture, file, document);
            require(glowFile.isFile() && mchorse.bbs_fsp.paint.GlowPaint.glowTexture(texture) != null, "saving writes the glowing paint beside the texture");
            mchorse.bbs_fsp.paint.GlowPaint.setGlow(glowLayer, false);
            mchorse.bbs_fsp.paint.GlowPaint.save(texture, file, document);
            require(!glowFile.exists() && mchorse.bbs_fsp.paint.GlowPaint.glowTexture(texture) == null, "a texture without glowing layers loses its glowing paint");
            mchorse.bbs_fsp.paint.GlowPaint.setGlow(glowLayer, true);
            mchorse.bbs_fsp.paint.GlowPaint.save(texture, file, document);
            require(mchorse.bbs_fsp.paint.GlowPaint.glowTexture(texture) != null, "glowing paint comes back on the next save");
            require(mchorse.bbs_fsp.paint.GlowPaint.glowLink(Link.assets("textures/a_glow.png")) == null, "a glowing companion has none of its own");
            document.delete();
        });
        this.run("glowing model at night", 60, (client) ->
        {
            skipOnboarding();

            UIDashboard dashboard = BBSModClient.getDashboard();

            UIScreen.open(dashboard);

            UIFilmPanel panel = dashboard.getPanel(UIFilmPanel.class);
            Film film = new Film();
            IdleClip camera = new IdleClip();
            double x = client.player.getX();
            double y = client.player.getY();
            double z = client.player.getZ();

            dashboard.setPanel(panel);
            String model = glowModel();

            film.setId("bbs_fsp_glow_devtest");

            for (int i = 0; i < 2; i++)
            {
                Replay replay = film.replays.addReplay();
                mchorse.bbs_mod.forms.forms.ModelForm form = new mchorse.bbs_mod.forms.forms.ModelForm();

                form.model.set(model);
                form.texture.set(i == 0 ? texture : Link.assets("textures/bbs_fsp_glow_devtest_plain.png"));
                replay.form.set(form);
                replay.keyframes.x.insert(0, x - 0.6D + i * 1.2D);
                replay.keyframes.y.insert(0, y + 1D);
                replay.keyframes.z.insert(0, z - 3D);
            }

            try
            {
                java.nio.file.Files.copy(BBSMod.getAssetsPath(texture.path).toPath(), BBSMod.getAssetsPath("textures/bbs_fsp_glow_devtest_plain.png").toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }
            catch (java.io.IOException e)
            {
                throw new IllegalStateException("could not copy the test texture", e);
            }

            camera.duration.set(200);
            camera.position.set(new Position((float) x, (float) y + 2.2F, (float) z, 0F, 5F));
            film.camera.addClip(camera);
            client.getServer().getOverworld().setTimeOfDay(18000L);
            client.world.setTimeOfDay(18000L);

            panel.fill(film);
            panel.showPanel(panel.cameraEditor);
            panel.setCursor(0);
        });
        this.screenshot("bbs_fsp_glow_paint_night");
        this.run("back to day", 5, (client) ->
        {
            client.getServer().getOverworld().setTimeOfDay(6000L);
            client.world.setTimeOfDay(6000L);
            client.setScreen(null);
        });
    }

    private FormRenderingContext referenceContext(UIFilmPanel panel)
    {
        IEntity entity = panel.getController().getEntities().get(this.reference.getId());

        require(entity != null, "the reference has its entity in the editor");

        return new FormRenderingContext().set(FormRenderType.ENTITY, entity, new net.minecraft.client.util.math.MatrixStack(), 0xF000F0, 0, 0F);
    }

    private static void pressKey(MinecraftClient client, int key)
    {
        keyEvent(client, key, GLFW.GLFW_PRESS);
        keyEvent(client, key, GLFW.GLFW_RELEASE);
    }

    private static void keyEvent(MinecraftClient client, int key, int action)
    {
        long window = client.getWindow().getHandle();

        CanvasDevInput.run(() -> client.keyboard.onKey(window, key, 0, action, 0));
    }

    private void graffitiDrag(float[][] uv)
    {
        this.run("move to the graffiti stroke start", 2, (client) -> this.move(client, graffitiPoint(uv[0])));
        this.run("press on the graffiti", 2, (client) -> client.currentScreen.mouseClicked(this.cursor[0], this.cursor[1], 0));

        for (int i = 1; i < uv.length; i++)
        {
            float[] point = uv[i];

            this.run("drag on the graffiti", 2, (client) -> this.move(client, graffitiPoint(point)));
        }

        this.run("release on the graffiti", 2, (client) -> client.currentScreen.mouseReleased(this.cursor[0], this.cursor[1], 0));
    }

    private static double[] graffitiPoint(float[] uv)
    {
        UIGraffitiEditor editor = UIGraffitiEditor.getCurrent();

        if (editor.isFlat())
        {
            Area area = editor.getCenter();
            GraffitiPicture picture = editor.getSession().getPicture();
            float size = Math.min(area.w * 0.9F / picture.width, area.h * 0.9F / picture.height);

            return new double[] {area.mx() + (uv[0] - 0.5F) * picture.width * size, area.my() + (uv[1] - 0.5F) * picture.height * size};
        }

        GraffitiScene.Capture capture = GraffitiScene.get(editor.getSession().path);

        require(capture != null, "the graffiti is on screen in the editor");

        float[] point = capture.project(editor.getViewport(), uv[0], uv[1]);

        require(point != null, "the graffiti is in front of the camera");

        return new double[] {point[0], point[1]};
    }

    /** A film with one replay wearing a graffiti, standing in front of a still camera. */
    /**
     * The Blockbench projects named by {@code BBS_FSP_BBMODEL} (a path list), each copied into a model
     * folder of its own, loaded and filmed in a row; skipped when the variable isn't set.
     */
    private void bbmodels()
    {
        String extra = System.getenv("BBS_FSP_BBMODEL");

        if (extra == null || extra.isBlank())
        {
            return;
        }

        List<String> ids = new java.util.ArrayList<>();

        this.run("Blockbench projects", 0, (client) ->
        {
            for (String path : extra.split(java.io.File.pathSeparator))
            {
                java.io.File source = new java.io.File(path);

                if (!source.isFile())
                {
                    continue;
                }

                String name = source.getName();
                String id = "bbs_fsp_extra_" + name.substring(0, name.lastIndexOf('.')).toLowerCase().replaceAll("[^a-z0-9_]", "_");
                java.io.File folder = BBSMod.getAssetsPath("models/" + id);

                folder.mkdirs();

                try
                {
                    java.nio.file.Files.copy(source.toPath(), new java.io.File(folder, name).toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                }
                catch (Exception e)
                {
                    throw new AssertionError("could not copy " + path, e);
                }

                mchorse.bbs_mod.cubic.ModelInstance model = BBSModClient.getModels().loadModel(id);

                require(model != null, id + " loads");
                BbsFspMod.LOGGER.info("[in-game check] {}: materials {}, texture {}", id, model.materials, model.getTexture());
                ids.add(id);
            }
        });
        this.run("open the Blockbench film", 60, (client) ->
        {
            skipOnboarding();

            UIDashboard dashboard = BBSModClient.getDashboard();

            UIScreen.open(dashboard);

            UIFilmPanel panel = dashboard.getPanel(UIFilmPanel.class);
            Film film = new Film();
            IdleClip camera = new IdleClip();
            double x = client.player.getX();
            double y = client.player.getY();
            double z = client.player.getZ();

            dashboard.setPanel(panel);
            film.setId("bbs_fsp_bbmodel_devtest");

            for (int i = 0; i < ids.size(); i++)
            {
                Replay replay = film.replays.addReplay();
                mchorse.bbs_mod.forms.forms.ModelForm form = new mchorse.bbs_mod.forms.forms.ModelForm();

                form.model.set(ids.get(i));
                replay.form.set(form);
                replay.keyframes.x.insert(0, x - 9D + i * 3D);
                replay.keyframes.y.insert(0, y + 1D);
                replay.keyframes.z.insert(0, z - 12D);
            }

            camera.duration.set(200);
            camera.position.set(new Position((float) x, (float) y + 4F, (float) z + 2F, 0F, 10F));
            film.camera.addClip(camera);

            panel.fill(film);
            panel.setCursor(0);
        });
        this.screenshot("bbs_fsp_bbmodel_1204");
        this.run("close the Blockbench film", 5, (client) -> client.setScreen(null));
    }

    private static Replay openGraffitiFilm(MinecraftClient client)
    {
        skipOnboarding();

        UIDashboard dashboard = BBSModClient.getDashboard();

        UIScreen.open(dashboard);

        UIFilmPanel panel = dashboard.getPanel(UIFilmPanel.class);
        Film film = new Film();
        Replay replay = film.replays.addReplay();
        GraffitiForm form = new GraffitiForm();
        IdleClip camera = new IdleClip();
        double x = client.player.getX();
        double y = client.player.getY() + 2D;
        double z = client.player.getZ();

        dashboard.setPanel(panel);
        film.setId("bbs_fsp_graffiti_devtest");
        form.transform.get().scale.set(3F, 3F, 3F);
        replay.form.set(form);
        replay.keyframes.x.insert(0, x);
        replay.keyframes.y.insert(0, y);
        replay.keyframes.z.insert(0, z - 4D);
        camera.duration.set(40);
        camera.position.set(new Position((float) x, (float) y, (float) z, 0F, 0F));
        film.camera.addClip(camera);

        panel.fill(film);
        panel.showPanel(panel.replayEditor);
        panel.replayEditor.setReplay(replay);
        panel.setCursor(0);

        return replay;
    }

    private void drag(int[][] cells)
    {
        this.run("move to the stroke start", 2, (client) -> this.move(client, cellToMenu(client, this.clip, cells[0][0], cells[0][1])));
        this.run("press", 2, (client) -> client.currentScreen.mouseClicked(this.cursor[0], this.cursor[1], 0));

        for (int i = 1; i < cells.length; i++)
        {
            int[] cell = cells[i];

            this.run("drag to " + cell[0] + "," + cell[1], 2, (client) -> this.move(client, cellToMenu(client, this.clip, cell[0], cell[1])));
        }

        this.run("release", 2, (client) -> client.currentScreen.mouseReleased(this.cursor[0], this.cursor[1], 0));
    }

    private void click()
    {
        this.run("move to click", 3, (client) -> this.move(client, this.cursor));
        this.run("click", 3, (client) ->
        {
            client.currentScreen.mouseClicked(this.cursor[0], this.cursor[1], 0);
            client.currentScreen.mouseReleased(this.cursor[0], this.cursor[1], 0);
        });
    }

    private void screenshot(String name)
    {
        this.run("screenshot " + name, 2, (client) -> ScreenshotRecorder.saveScreenshot(client.runDirectory, name + ".png",
            client.getFramebuffer(), (message) -> BbsFspMod.LOGGER.info("[in-game check] screenshot {}: {}", name, message.getString())));
    }

    /** Move the cursor through the game's own handler, given a position in menu coordinates. */
    private void move(MinecraftClient client, double[] menu)
    {
        Window window = client.getWindow();

        this.cursor = menu;
        CanvasDevInput.run(() -> ((MouseInvoker) client.mouse).bbsFspDevtest$onCursorPos(window.getHandle(),
            menu[0] * window.getWidth() / window.getScaledWidth(),
            menu[1] * window.getHeight() / window.getScaledHeight()));
    }

    private static void fill(CanvasLayerData layer, int x1, int x2, int y1, int y2, int color)
    {
        for (int y = y1; y < y2; y++)
        {
            for (int x = x1; x < x2; x++)
            {
                layer.pixels[y * WIDTH + x] = color;
            }
        }

        layer.touch();
    }

    private static boolean pressButton(Screen screen, String key)
    {
        if (!(screen instanceof CreateWorldScreen))
        {
            return false;
        }

        String label = Text.translatable(key).getString();

        for (var element : screen.children())
        {
            if (element instanceof ButtonWidget button && button.active && button.getMessage().getString().equals(label))
            {
                button.onPress();

                return true;
            }
        }

        return false;
    }

    /** The first-run welcome screen and the guided tours would sit over the editor and take the clicks. */
    private static void skipOnboarding()
    {
        Set<String> done = new HashSet<>();

        for (TourChapter chapter : List.of(Tours.DASHBOARD, Tours.FILM, Tours.MORPHING, Tours.MODEL_BLOCKS,
            Tours.PARTICLES, Tours.MODEL_EDITOR, Tours.TEXTURES, Tours.AUDIO))
        {
            done.add(chapter.id());
        }

        BBSSettings.onboardingWelcomeSeen.set(true);
        BBSSettings.onboardingToursDone.set(done);
    }

    private static CanvasClip openEditor(String id, int width, int height)
    {
        skipOnboarding();

        UIDashboard dashboard = BBSModClient.getDashboard();

        UIScreen.open(dashboard);

        UIFilmPanel panel = dashboard.getPanel(UIFilmPanel.class);
        Film film = new Film();
        CanvasClip clip = new CanvasClip();

        dashboard.setPanel(panel);
        film.setId(id);
        clip.layer.set(0);
        clip.tick.set(0);
        clip.duration.set(30);
        clip.width.set(width);
        clip.height.set(height);
        clip.ensureValidData();
        film.camera.addClip(clip);

        panel.fill(film);
        panel.showPanel(panel.cameraEditor);
        panel.cameraEditor.pickClip(clip);
        panel.setCursor(0);

        return clip;
    }

    private static UIIcon editorIcon(int index, Object icon)
    {
        UIIcon button = find(UICanvasBrushEditor.class).getChildren(UIIcon.class).get(index);

        require(button.getIcon() == icon, "brush editor button " + index + " has the expected icon");

        return button;
    }

    private static UIIcon eyedropperButton()
    {
        for (UIIcon icon : find(UICanvasClip.class).getChildren(UIIcon.class))
        {
            if (icon.getIcon() == Icons.EYEDROPPER)
            {
                return icon;
            }
        }

        throw new AssertionError("the eyedropper button is in the canvas clip panel");
    }

    private static <T> T find(Class<T> type)
    {
        List<T> found = BBSModClient.getDashboard().getRoot().getChildren(type);

        return found.isEmpty() ? null : found.get(0);
    }

    private static CanvasLayerData layer(CanvasClip clip, String id)
    {
        return layer(clip.getFrameAtLocalTick(0), id);
    }

    private static CanvasLayerData layer(CanvasFrameData frame, String id)
    {
        for (CanvasLayerData layer : frame.layers)
        {
            if (layer.id.equals(id))
            {
                return layer;
            }
        }

        throw new AssertionError("the frame has a layer " + id);
    }

    private static boolean near(CanvasLayerData layer, int x, int y, int color)
    {
        return near(layer, WIDTH, HEIGHT, x, y, color);
    }

    private static boolean near(CanvasLayerData layer, int width, int height, int x, int y, int color)
    {
        for (int dy = -1; dy <= 1; dy++)
        {
            for (int dx = -1; dx <= 1; dx++)
            {
                int cx = x + dx;
                int cy = y + dy;

                if (cx >= 0 && cy >= 0 && cx < width && cy < height && layer.pixels[cy * width + cx] == color)
                {
                    return true;
                }
            }
        }

        return false;
    }

    private static long count(CanvasLayerData layer, int color)
    {
        long count = 0;

        for (int pixel : layer.pixels)
        {
            if (pixel == color)
            {
                count += 1;
            }
        }

        return count;
    }

    private static double[] cellToMenu(MinecraftClient client, CanvasClip clip, int x, int y)
    {
        Area viewport = BBSModClient.getDashboard().getPanel(UIFilmPanel.class).preview.getViewport();

        return CanvasViewportMath.screenAt(x, y, viewport.x, viewport.y, viewport.w, viewport.h,
            clip.width.get(), clip.height.get(), clip.offsetX.get(), clip.offsetY.get(), clip.rotation.get());
    }

    private static double[] reveal(MinecraftClient client, UIElement element)
    {
        for (UIElement parent = element.getParent(); parent != null; parent = parent.getParent())
        {
            if (parent instanceof UIScrollView view && view.scroll.direction == ScrollDirection.VERTICAL)
            {
                view.scroll.setScroll(element.area.y - view.area.y - 20);
                view.scroll.clamp();

                break;
            }
        }

        return toMenu(element.area.mx(), element.area.my(), element);
    }

    private static double[] toMenu(double x, double y, UIElement element)
    {
        for (UIElement parent = element.getParent(); parent != null; parent = parent.getParent())
        {
            if (parent instanceof UIScrollView view)
            {
                if (view.scroll.direction == ScrollDirection.VERTICAL)
                {
                    y -= view.scroll.getScroll();
                }
                else
                {
                    x -= view.scroll.getScroll();
                }
            }
        }

        return new double[] {x, y};
    }

    private static void require(boolean condition, String what)
    {
        if (!condition)
        {
            throw new AssertionError(what);
        }

        BbsFspMod.LOGGER.info("[in-game check] ok: {}", what);
    }
}
