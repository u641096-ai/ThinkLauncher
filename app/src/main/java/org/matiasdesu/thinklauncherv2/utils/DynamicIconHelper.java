package org.matiasdesu.thinklauncherv2.utils;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BlendMode;
import android.graphics.BlendModeColorFilter;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Build;
import android.util.TypedValue;
import java.io.File;

public class DynamicIconHelper {

    public static Drawable getAppIcon(Context context, String packageName, boolean useDynamic, int theme,
            boolean iconBackground) throws PackageManager.NameNotFoundException {
        return getAppIcon(context, packageName, useDynamic, theme, iconBackground, false, false,
                IconShapeHelper.SHAPE_SYSTEM);
    }

    public static Drawable getAppIcon(Context context, String packageName, boolean useDynamic, int theme,
            boolean iconBackground, boolean dynamicColors) throws PackageManager.NameNotFoundException {
        return getAppIcon(context, packageName, useDynamic, theme, iconBackground, dynamicColors, false,
                IconShapeHelper.SHAPE_SYSTEM);
    }

    public static Drawable getAppIcon(Context context, String packageName, boolean useDynamic, int theme,
            boolean iconBackground, boolean dynamicColors, int iconShape) throws PackageManager.NameNotFoundException {
        return getAppIcon(context, packageName, useDynamic, theme, iconBackground, dynamicColors, false, iconShape);
    }

    public static Drawable getAppIcon(Context context, String packageName, boolean useDynamic, int theme,
            boolean iconBackground, boolean dynamicColors, boolean invertIconColors)
            throws PackageManager.NameNotFoundException {
        return getAppIcon(context, packageName, useDynamic, theme, iconBackground, dynamicColors, invertIconColors,
                IconShapeHelper.SHAPE_SYSTEM);
    }

    private static Drawable loadCustomIcon(Context context, String packageName) {
        if (context == null || packageName == null || packageName.isEmpty()) {
            return null;
        }
        try {
            File baseDir = context.getExternalFilesDir(null);
            if (baseDir == null) {
                return null;
            }
            File iconsDir = new File(baseDir, "icons");
            if (!iconsDir.exists()) {
                iconsDir.mkdirs();
                return null;
            }

            File customFile = new File(iconsDir, packageName + ".png");
            if (!customFile.exists() || !customFile.isFile()) {
                customFile = new File(iconsDir, packageName + ".jpg");
            }

            if (customFile.exists() && customFile.isFile() && customFile.length() > 0) {
                BitmapFactory.Options boundsOptions = new BitmapFactory.Options();
                boundsOptions.inJustDecodeBounds = true;
                BitmapFactory.decodeFile(customFile.getAbsolutePath(), boundsOptions);

                int sampleSize = 1;
                int maxDim = Math.max(boundsOptions.outWidth, boundsOptions.outHeight);
                while (maxDim / sampleSize > 256) {
                    sampleSize *= 2;
                }

                BitmapFactory.Options decodeOptions = new BitmapFactory.Options();
                decodeOptions.inSampleSize = sampleSize;
                Bitmap bitmap = BitmapFactory.decodeFile(customFile.getAbsolutePath(), decodeOptions);

                if (bitmap != null) {
                    return new BitmapDrawable(context.getResources(), bitmap);
                }
            }
        } catch (Throwable t) {
        }
        return null;
    }

    public static Drawable getAppIcon(Context context, String packageName, boolean useDynamic, int theme,
            boolean iconBackground, boolean dynamicColors, boolean invertIconColors, int iconShape)
            throws PackageManager.NameNotFoundException {

        Drawable customIcon = loadCustomIcon(context, packageName);
        if (customIcon != null) {
            return applyShapeIfNeeded(context, customIcon, iconShape, iconBackground);
        }

        PackageManager pm = context.getPackageManager();

        Drawable icon = pm.getApplicationIcon(packageName);

        if (useDynamic && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            if (icon instanceof AdaptiveIconDrawable) {
                AdaptiveIconDrawable adaptiveIcon = (AdaptiveIconDrawable) icon;

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Drawable monochromeDrawable = adaptiveIcon.getMonochrome();
                    if (monochromeDrawable != null) {
                        int[] colors = getDynamicColors(context, theme, iconBackground, invertIconColors, dynamicColors);
                        int iconColor = colors[0];
                        int backgroundColor = colors[1];

                        Drawable tintedMonochrome;
                        if (monochromeDrawable.getConstantState() != null) {
                            tintedMonochrome = monochromeDrawable.getConstantState().newDrawable(context.getResources())
                                    .mutate();
                        } else {
                            tintedMonochrome = monochromeDrawable.mutate();
                        }

                        if (tintedMonochrome.getIntrinsicWidth() > 0 && tintedMonochrome.getIntrinsicHeight() > 0) {
                            tintedMonochrome.setBounds(0, 0, tintedMonochrome.getIntrinsicWidth(),
                                    tintedMonochrome.getIntrinsicHeight());
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            tintedMonochrome.setColorFilter(new BlendModeColorFilter(iconColor, BlendMode.SRC_IN));
                        } else {
                            tintedMonochrome.setColorFilter(iconColor, PorterDuff.Mode.SRC_IN);
                        }

                        tintedMonochrome.setFilterBitmap(true);

                        if (iconShape != IconShapeHelper.SHAPE_SYSTEM && iconBackground) {
                            int size = 108;
                            Drawable shapedIcon = IconShapeHelper.createShapedIcon(context, tintedMonochrome,
                                    backgroundColor, iconShape, size, false);
                            if (shapedIcon != null) {
                                return shapedIcon;
                            }
                        }

                        if (!iconBackground) {
                            float expandFraction = -0.35f;
                            InsetDrawable expandedIcon = new InsetDrawable(tintedMonochrome, expandFraction);
                            return expandedIcon;
                        }

                        ColorDrawable themedBackground = new ColorDrawable(backgroundColor);

                        AdaptiveIconDrawable monochromeIcon = new AdaptiveIconDrawable(
                                themedBackground,
                                tintedMonochrome);

                        if (icon.getIntrinsicWidth() > 0 && icon.getIntrinsicHeight() > 0) {
                            monochromeIcon.setBounds(0, 0, icon.getIntrinsicWidth(), icon.getIntrinsicHeight());
                        }

                        return monochromeIcon;
                    }
                }
            }
        }

        return applyShapeIfNeeded(context, icon, iconShape, iconBackground);
    }

    private static Drawable applyShapeIfNeeded(Context context, Drawable drawable, int iconShape,
            boolean iconBackground) {
        if (iconShape != IconShapeHelper.SHAPE_SYSTEM && iconBackground) {
            int size = 108;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable instanceof AdaptiveIconDrawable) {
                AdaptiveIconDrawable adaptiveIcon = (AdaptiveIconDrawable) drawable;
                Drawable bg = adaptiveIcon.getBackground();
                Drawable fg = adaptiveIcon.getForeground();

                if (bg != null && fg != null) {
                    try {
                        Drawable shaped = IconShapeHelper.createShapedIcon(context, fg.mutate(), bg.mutate(), iconShape, size);
                        if (shaped != null) return shaped;
                    } catch (Exception e) {
                    }
                }
            }

            return IconShapeHelper.applyShapeMask(context, drawable, iconShape, size);
        }
        return drawable;
    }

    public static int[] getDynamicColors(Context context, int theme, boolean iconBackground) {
        return getDynamicColors(context, theme, iconBackground, false);
    }

    public static int[] getDynamicColors(Context context, int theme, boolean iconBackground, boolean invertIconColors, boolean useMaterialYou) {
        int iconColor;
        int backgroundColor;
        boolean isDark = ThemeUtils.isDarkTheme(theme, context);

        if (context != null && theme == ThemeUtils.THEME_CUSTOM) {
            int customBg = ThemeUtils.getBgColor(theme, context);
            int customTx = ThemeUtils.getTextColor(theme, context);

            if (iconBackground) {
                backgroundColor = customTx;
                iconColor = customBg;
            } else {
                backgroundColor = customBg;
                iconColor = customTx;
            }

            if (invertIconColors) {
                int temp = iconColor;
                iconColor = backgroundColor;


            backgroundColor = temp;
}
return new int[] { iconColor, backgroundColor };
}
if (useMaterialYou && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
try {
if (!isDark) {
if (iconBackground) {
iconColor = context.getResources().getColor(android.R.color.system_accent2_50,
context.getTheme());
backgroundColor = context.getResources().getColor(android.R.color.system_accent1_700,
context.getTheme());
} else {
iconColor = context.getResources().getColor(android.R.color.system_accent1_700,
context.getTheme());
backgroundColor = ThemeUtils.getBgColor(theme, context);
}
} else {
if (iconBackground) {
iconColor = context.getResources().getColor(android.R.color.system_accent2_900,
context.getTheme());
backgroundColor = context.getResources().getColor(android.R.color.system_accent1_100,
context.getTheme());
} else {
iconColor = context.getResources().getColor(android.R.color.system_accent1_100,
context.getTheme());
backgroundColor = ThemeUtils.getBgColor(theme, context);
}
}
if (invertIconColors) {
int temp = iconColor;
iconColor = backgroundColor;
backgroundColor = temp;
}
return new int[] { iconColor, backgroundColor };
} catch (Exception e) {
}
}
if (iconBackground) {
iconColor = isDark ? Color.BLACK : Color.WHITE;
backgroundColor = isDark ? Color.WHITE : Color.BLACK;
} else {
iconColor = isDark ? Color.WHITE : Color.BLACK;
backgroundColor = ThemeUtils.getBgColor(theme, context);
}
if (invertIconColors) {
int temp = iconColor;
iconColor = backgroundColor;
backgroundColor = temp;
}
return new int[] { iconColor, backgroundColor };
}
public static int[] getDynamicColors(Context context, int theme, boolean iconBackground, boolean invertIconColors) {
return getDynamicColors(context, theme, iconBackground, invertIconColors, true);
}
private static int getThemedIconColor(Context context) {
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
try {
TypedValue typedValue = new TypedValue();
context.getTheme().resolveAttribute(android.R.attr.colorAccent, typedValue, true);
return typedValue.data;
} catch (Exception e) {
}
}
return Color.parseColor("#1976D2");
}
private static int adjustAlpha(int color, float factor) {
int alpha = Math.round(Color.alpha(color) * factor);
int red = Color.red(color);
int green = Color.green(color);
int blue = Color.blue(color);
return Color.argb(alpha, red, green, blue);
}
public static boolean hasMonochromeIcon(Context context, String packageName) {
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
try {
PackageManager pm = context.getPackageManager();
Drawable icon = pm.getApplicationIcon(packageName);
if (icon instanceof AdaptiveIconDrawable) {
AdaptiveIconDrawable adaptiveIcon = (AdaptiveIconDrawable) icon;
Drawable monochromeLayer = adaptiveIcon.getMonochrome();
return monochromeLayer != null;
}
} catch (Exception e) {
return false;
}
}
return false;
}
public static Drawable createSpecialIcon(Context context, int drawableResId, int theme, boolean iconBackground,
boolean dynamicColors) {
return createSpecialIcon(context, drawableResId, theme, iconBackground, dynamicColors, false,
IconShapeHelper.SHAPE_SYSTEM);
}
public static Drawable createSpecialIcon(Context context, int drawableResId, int theme, boolean iconBackground,
boolean dynamicColors, boolean invertIconColors) {
return createSpecialIcon(context, drawableResId, theme, iconBackground, dynamicColors, invertIconColors,
IconShapeHelper.SHAPE_SYSTEM);
}
public static Drawable createSpecialIcon(Context context, int drawableResId, int theme, boolean iconBackground,
boolean dynamicColors, boolean invertIconColors, int iconShape) {
Drawable iconDrawable = context.getResources().getDrawable(drawableResId, context.getTheme()).mutate();
int[] colors = getDynamicColors(context, theme, iconBackground, invertIconColors, dynamicColors);
int iconColor = colors[0];
int backgroundColor = colors[1];
if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
iconDrawable.setColorFilter(new BlendModeColorFilter(iconColor, BlendMode.SRC_IN));
} else {
iconDrawable.setColorFilter(iconColor, PorterDuff.Mode.SRC_IN);
}
if (iconBackground && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
if (iconShape != IconShapeHelper.SHAPE_SYSTEM) {
int size = 108;
Drawable shapedIcon = IconShapeHelper.createShapedIcon(context, iconDrawable, backgroundColor,
iconShape, size);
if (shapedIcon != null) {
return shapedIcon;
}
}
ColorDrawable bgDrawable = new ColorDrawable(backgroundColor);
float insetFraction = 0.30f;
InsetDrawable insetIcon = new InsetDrawable(iconDrawable, insetFraction);
AdaptiveIconDrawable adaptiveIcon = new AdaptiveIconDrawable(bgDrawable, insetIcon);
return adaptiveIcon;
}
float expandFraction = 0.15f;
InsetDrawable expandedIcon = new InsetDrawable(iconDrawable, expandFraction);
return expandedIcon;
}
}
