package com.custom.universalencyclopedia.compat;

import net.minecraft.world.item.ItemStack;

import java.lang.reflect.Method;
import java.util.Optional;

public class JeiCompat {

    public static void showRecipes(ItemStack stack) {
        showInternal(stack, false);
    }

    public static void showUses(ItemStack stack) {
        showInternal(stack, true);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void showInternal(ItemStack stack, boolean isUses) {
        if (stack.isEmpty()) {
            return;
        }
        try {
            Class<?> internalClass = Class.forName("mezz.jei.common.Internal");
            Method getRuntime = internalClass.getMethod("getJeiRuntime");
            Object runtimeObj = getRuntime.invoke(null);
            if (runtimeObj instanceof Optional<?> opt) {
                runtimeObj = opt.orElse(null);
            }
            if (runtimeObj == null) {
                return;
            }

            Method getRecipesGui = runtimeObj.getClass().getMethod("getRecipesGui");
            Object recipesGui = getRecipesGui.invoke(runtimeObj);

            Method getIngredientManager = runtimeObj.getClass().getMethod("getIngredientManager");
            Object ingredientManager = getIngredientManager.invoke(runtimeObj);

            Class<?> vanillaTypesClass = Class.forName("mezz.jei.api.constants.VanillaTypes");
            Object itemStackType = vanillaTypesClass.getField("ITEM_STACK").get(null);

            Class<?> ingredientTypeClass = Class.forName("mezz.jei.api.ingredients.IIngredientType");
            Method createTyped = ingredientManager.getClass().getMethod("createTypedIngredient", ingredientTypeClass, Object.class);
            Optional<?> typedOpt = (Optional<?>) createTyped.invoke(ingredientManager, itemStackType, stack);

            if (typedOpt.isPresent()) {
                Method getJeiHelpers = runtimeObj.getClass().getMethod("getJeiHelpers");
                Object jeiHelpers = getJeiHelpers.invoke(runtimeObj);

                Method getFocusFactory = jeiHelpers.getClass().getMethod("getFocusFactory");
                Object focusFactory = getFocusFactory.invoke(jeiHelpers);

                Class<?> roleClass = Class.forName("mezz.jei.api.recipe.RecipeIngredientRole");
                Object role = Enum.valueOf((Class<Enum>) roleClass, isUses ? "INPUT" : "OUTPUT");

                Class<?> typedIngredientClass = Class.forName("mezz.jei.api.ingredients.ITypedIngredient");
                Method createFocus = focusFactory.getClass().getMethod("createFocus", roleClass, typedIngredientClass);
                Object focus = createFocus.invoke(focusFactory, role, typedOpt.get());

                Class<?> focusClass = Class.forName("mezz.jei.api.recipe.IFocus");
                Method showMethod = recipesGui.getClass().getMethod("show", focusClass);
                showMethod.invoke(recipesGui, focus);
            }
        } catch (Throwable ignored) {
        }
    }
}