package mchorse.bbs_fsp.test;

import mchorse.bbs_fsp.BbsFspMod;
import mchorse.bbs_fsp.curve.FspCurves;
import mchorse.bbs_fsp.paint.GlowPaint;
import mchorse.bbs_mod.BBSMod;
import mchorse.bbs_mod.BBSModClient;
import mchorse.bbs_mod.camera.clips.misc.CurveClip;
import mchorse.bbs_mod.camera.clips.overwrite.IdleClip;
import mchorse.bbs_mod.camera.data.Position;
import mchorse.bbs_mod.film.Film;
import mchorse.bbs_mod.film.replays.Replay;
import mchorse.bbs_mod.forms.forms.ModelForm;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.ui.dashboard.UIDashboard;
import mchorse.bbs_mod.ui.dashboard.textures.data.Document;
import mchorse.bbs_mod.ui.dashboard.textures.data.TextureLayer;
import mchorse.bbs_mod.ui.film.UIFilmPanel;
import mchorse.bbs_mod.ui.framework.UIScreen;
import mchorse.bbs_mod.utils.PNGEncoder;
import mchorse.bbs_mod.utils.colors.Color;
import mchorse.bbs_mod.utils.resources.Pixels;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.MinecraftClient;

import java.io.File;
import java.util.Arrays;

/**
 * The 0.4.0 features that hook into Minecraft 1.21.11's own sky, fog and weather code: the curve
 * clip's sky and weather channels in a film, and glowing paint on a model at night.
 */
public final class FeaturesClientGameTest implements FabricClientGameTest
{
    private static final Link TEXTURE = Link.assets("textures/bbs_fsp_glow_gametest.png");
    private static final Link PLAIN = Link.assets("textures/bbs_fsp_glow_gametest_plain.png");

    @Override
    public void runTest(ClientGameTestContext context)
    {
        context.getInput().resizeWindow(1600, 900);

        try (TestSingleplayerContext singleplayer = context.worldBuilder().create())
        {
            singleplayer.getClientWorld().waitForChunksRender();

            context.runOnClient((client) ->
            {
                for (Class<?> type : new Class<?>[] {
                    net.minecraft.client.render.SkyRendering.class,
                    net.minecraft.client.render.fog.AtmosphericFogModifier.class,
                    net.minecraft.client.render.WeatherRendering.class,
                    net.minecraft.world.World.class,
                    mchorse.bbs_mod.forms.renderers.ModelFormRenderer.class,
                    mchorse.bbs_mod.ui.dashboard.textures.layers.UILayerElement.class,
                    mchorse.bbs_mod.ui.dashboard.textures.layers.UILayersPanel.class,
                    mchorse.bbs_mod.ui.dashboard.textures.UITextureEditor.class,
                    mchorse.bbs_mod.ui.film.replays.UIReplaysEditor.class})
                {
                    require(Arrays.stream(type.getDeclaredMethods()).anyMatch((m) -> m.getName().contains("bbsFsp$")),
                        "the 0.4.0 mixins apply to " + type.getSimpleName());
                }
            });

            /* Snow, fog and a tilted sun from a curve clip */
            context.runOnClient(FeaturesClientGameTest::openCurveFilm);
            context.waitTicks(40);
            context.runOnClient((client) ->
            {
                require(FspCurves.snows(), "the curve clip makes it snow");
                require(FspCurves.fogDensity() > 0F, "the curve clip thickens the fog");
                require(Math.abs(FspCurves.sunRotationX() - 30F) < 0.01F, "the curve clip tilts the sun");
                require(client.world.getRainGradient(1F) > 0.5F, "the world sees the curve clip's weather");
            });
            context.takeScreenshot("bbs_fsp_curve_snow_fog");

            /* Glowing paint at night */
            singleplayer.getServer().runCommand("time set 18000");
            context.runOnClient(FeaturesClientGameTest::openGlowFilm);
            context.waitTicks(40);
            context.runOnClient((client) -> require(GlowPaint.glowTexture(TEXTURE) != null && GlowPaint.glowTexture(PLAIN) == null,
                "only the texture saved with glowing layers has glowing paint"));
            context.takeScreenshot("bbs_fsp_glow_paint_night");
            singleplayer.getServer().runCommand("time set 6000");
            context.runOnClient((client) -> client.setScreen(null));
        }
    }

    private static UIFilmPanel openPanel()
    {
        GraffitiClientGameTest.skipOnboarding();

        UIDashboard dashboard = BBSModClient.getDashboard();

        UIScreen.open(dashboard);

        UIFilmPanel panel = dashboard.getPanel(UIFilmPanel.class);

        dashboard.setPanel(panel);

        return panel;
    }

    private static void openCurveFilm(MinecraftClient client)
    {
        UIFilmPanel panel = openPanel();
        Film film = new Film();
        IdleClip camera = new IdleClip();
        CurveClip curve = new CurveClip();

        film.setId("bbs_fsp_curve_gametest");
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
    }

    private static void openGlowFilm(MinecraftClient client)
    {
        writeTextures();

        UIFilmPanel panel = openPanel();
        Film film = new Film();
        IdleClip camera = new IdleClip();
        double x = client.player.getX();
        double y = client.player.getY();
        double z = client.player.getZ();

        String model = glowModel();

        film.setId("bbs_fsp_glow_gametest");

        for (int i = 0; i < 2; i++)
        {
            Replay replay = film.replays.addReplay();
            ModelForm form = new ModelForm();

            form.model.set(model);
            form.texture.set(i == 0 ? TEXTURE : PLAIN);
            replay.form.set(form);
            replay.keyframes.x.insert(0, x - 0.6D + i * 1.2D);
            replay.keyframes.y.insert(0, y + 1D);
            replay.keyframes.z.insert(0, z - 3D);
        }

        camera.duration.set(200);
        camera.position.set(new Position((float) x, (float) y + 2.2F, (float) z, 0F, 5F));
        film.camera.addClip(camera);

        panel.fill(film);
        panel.showPanel(panel.cameraEditor);
        panel.setCursor(0);
    }

    /** BBS's own Steve, copied out of its jar into a model folder of the test's own. */
    private static String glowModel()
    {
        String id = "bbs_fsp_glow_steve";
        java.io.File folder = BBSMod.getAssetsPath("models/" + id);

        folder.mkdirs();

        for (String name : new String[] {"steve.bbs.json", "steve.png", "config.json"})
        {
            try (java.io.InputStream in = FeaturesClientGameTest.class.getResourceAsStream("/assets/bbs/assets/models/player/steve/" + name))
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

    /** A dull texture with a glowing checker on it, and a copy of it without glowing paint. */
    private static void writeTextures()
    {
        Document document = new Document(TEXTURE);
        Pixels base = Pixels.fromSize(64, 64);
        Pixels glow = Pixels.fromSize(64, 64);
        Color color = new Color();

        for (int x = 0; x < 64; x++)
        {
            for (int y = 0; y < 64; y++)
            {
                base.setColor(x, y, color.set(0.35F, 0.3F, 0.3F, 1F));
                glow.setColor(x, y, (x / 4 + y / 4) % 2 == 0 ? color.set(0.1F, 1F, 0.3F, 1F) : color.set(0F, 0F, 0F, 0F));
            }
        }

        base.rewindBuffer();
        glow.rewindBuffer();
        document.width = 64;
        document.height = 64;
        document.layers.add(new TextureLayer("Base", base));
        document.layers.add(new TextureLayer(GlowPaint.MARKER + "Glow", glow));

        File file = BBSMod.getAssetsPath(TEXTURE.path);
        File plain = BBSMod.getAssetsPath(PLAIN.path);

        file.getParentFile().mkdirs();

        try
        {
            Pixels all = document.flatten();

            PNGEncoder.writeToFile(all, file);
            PNGEncoder.writeToFile(all, plain);
            all.delete();
        }
        catch (Exception e)
        {
            throw new IllegalStateException("could not write the test textures", e);
        }

        GlowPaint.save(TEXTURE, file, document);
        document.delete();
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
