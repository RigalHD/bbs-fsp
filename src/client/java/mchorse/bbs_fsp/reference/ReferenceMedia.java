package mchorse.bbs_fsp.reference;

import mchorse.bbs_fsp.BbsFspMod;
import mchorse.bbs_mod.BBSMod;
import mchorse.bbs_mod.resources.Link;
import mchorse.bbs_mod.ui.utils.UIUtils;

import java.io.File;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** The {@code assets/reference} folder: the pictures and videos references can show. */
public final class ReferenceMedia
{
    private ReferenceMedia()
    {}

    public static File folder()
    {
        return BBSMod.getAssetsPath(ReferenceForm.FOLDER);
    }

    /** Makes the folder, so it is there to drop files into. */
    public static void ensureFolder()
    {
        try
        {
            folder().mkdirs();
        }
        catch (SecurityException e)
        {
            BbsFspMod.LOGGER.warn("Could not create the reference folder", e);
        }
    }

    public static void openFolder()
    {
        ensureFolder();
        UIUtils.openFolder(folder());
    }

    /** Every picture and video in the folder and its subfolders, sorted by path. */
    public static List<Link> list()
    {
        List<Link> links = new ArrayList<>();

        try
        {
            for (Link link : BBSMod.getProvider().getLinksFromPath(Link.assets(ReferenceForm.FOLDER), true))
            {
                if (ReferenceForm.isMedia(link))
                {
                    links.add(link);
                }
            }
        }
        catch (RuntimeException e)
        {
            BbsFspMod.LOGGER.warn("Could not list the reference folder", e);
        }

        links.sort(Comparator.comparing((link) -> link.path));

        return links;
    }

    /** A file's path inside the reference folder, for lists. */
    public static String label(Link link)
    {
        String prefix = ReferenceForm.FOLDER + "/";

        return link.path.startsWith(prefix) ? link.path.substring(prefix.length()) : link.path;
    }
}
