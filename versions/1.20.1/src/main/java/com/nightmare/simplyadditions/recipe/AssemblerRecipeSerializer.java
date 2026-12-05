package com.nightmare.simplyadditions.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Forge 1.20.1 {@link RecipeSerializer} for {@link AssemblerRecipe}.
 */
public final class AssemblerRecipeSerializer implements RecipeSerializer<AssemblerRecipe> {
    @Override
    public AssemblerRecipe fromJson(ResourceLocation recipeId, JsonObject json) {
        Map<String, Ingredient> keyMap = parseKey(GsonHelper.getAsJsonObject(json, "key"));
        String[] rawPattern = parsePattern(GsonHelper.getAsJsonArray(json, "pattern"));
        String[] shrunk = shrink(rawPattern);
        int width = shrunk.length == 0 ? 0 : shrunk[0].length();
        int height = shrunk.length;
        NonNullList<Ingredient> ingredients = dissolvePattern(shrunk, keyMap, width, height);

        ItemStack result = ShapedRecipe.itemStackFromJson(GsonHelper.getAsJsonObject(json, "result"));
        int energyCost = Math.max(1, GsonHelper.getAsInt(json, "energy_cost"));
        int processTime = Math.max(1, GsonHelper.getAsInt(json, "process_time"));
        int requiredTier = Math.max(1, Math.min(3, GsonHelper.getAsInt(json, "required_tier", 1)));

        return new AssemblerRecipe(recipeId, width, height, ingredients, result, energyCost, processTime, requiredTier);
    }

    @Override
    public AssemblerRecipe fromNetwork(ResourceLocation recipeId, FriendlyByteBuf buf) {
        int width = buf.readVarInt();
        int height = buf.readVarInt();
        NonNullList<Ingredient> ingredients = NonNullList.withSize(width * height, Ingredient.EMPTY);
        for (int i = 0; i < ingredients.size(); i++) {
            ingredients.set(i, Ingredient.fromNetwork(buf));
        }
        ItemStack result = buf.readItem();
        int energyCost = buf.readVarInt();
        int processTime = buf.readVarInt();
        int requiredTier = buf.readVarInt();
        return new AssemblerRecipe(recipeId, width, height, ingredients, result, energyCost, processTime, requiredTier);
    }

    @Override
    public void toNetwork(FriendlyByteBuf buf, AssemblerRecipe recipe) {
        buf.writeVarInt(recipe.getWidth());
        buf.writeVarInt(recipe.getHeight());
        for (Ingredient ing : recipe.getIngredients()) {
            ing.toNetwork(buf);
        }
        buf.writeItem(recipe.getResult());
        buf.writeVarInt(recipe.getEnergyCost());
        buf.writeVarInt(recipe.getProcessTime());
        buf.writeVarInt(recipe.getRequiredTier());
    }

    private static Map<String, Ingredient> parseKey(JsonObject keyObj) {
        Map<String, Ingredient> map = new HashMap<>();
        for (Map.Entry<String, JsonElement> entry : keyObj.entrySet()) {
            String k = entry.getKey();
            if (k.length() != 1) {
                throw new JsonSyntaxException("Invalid key entry: '" + k + "' must be a single character");
            }
            if (" ".equals(k)) {
                throw new JsonSyntaxException("Invalid key entry: ' ' is a reserved symbol");
            }
            map.put(k, Ingredient.fromJson(entry.getValue(), false));
        }
        map.put(" ", Ingredient.EMPTY);
        return map;
    }

    private static String[] parsePattern(JsonArray arr) {
        if (arr.isEmpty() || arr.size() > 3) {
            throw new JsonSyntaxException("Invalid pattern: must have 1..3 rows");
        }
        String[] rows = new String[arr.size()];
        for (int i = 0; i < rows.length; i++) {
            String row = GsonHelper.convertToString(arr.get(i), "pattern[" + i + "]");
            if (row.length() > 3) {
                throw new JsonSyntaxException("Invalid pattern: row width > 3");
            }
            if (i > 0 && rows[0].length() != row.length()) {
                throw new JsonSyntaxException("Invalid pattern: all rows must share the same width");
            }
            rows[i] = row;
        }
        return rows;
    }

    private static String[] shrink(String[] rows) {
        int left = Integer.MAX_VALUE;
        int right = 0;
        int top = 0;
        int bottom = 0;
        for (int i = 0; i < rows.length; i++) {
            String s = rows[i];
            int first = firstNonSpace(s);
            left = Math.min(left, first);
            int last = lastNonSpace(s);
            right = Math.max(right, last);
            if (last < 0) {
                if (top == i) {
                    top++;
                }
                bottom++;
            } else {
                bottom = 0;
            }
        }
        if (rows.length == bottom) {
            return new String[0];
        }
        String[] out = new String[rows.length - bottom - top];
        for (int i = 0; i < out.length; i++) {
            out[i] = rows[i + top].substring(left, right + 1);
        }
        return out;
    }

    private static int firstNonSpace(String s) {
        int i = 0;
        while (i < s.length() && s.charAt(i) == ' ') {
            i++;
        }
        return i;
    }

    private static int lastNonSpace(String s) {
        int i = s.length() - 1;
        while (i >= 0 && s.charAt(i) == ' ') {
            i--;
        }
        return i;
    }

    private static NonNullList<Ingredient> dissolvePattern(String[] pattern, Map<String, Ingredient> keys, int width, int height) {
        NonNullList<Ingredient> out = NonNullList.withSize(width * height, Ingredient.EMPTY);
        Set<String> unused = new HashSet<>(keys.keySet());
        unused.remove(" ");
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                String ch = pattern[y].substring(x, x + 1);
                Ingredient ing = keys.get(ch);
                if (ing == null) {
                    throw new JsonSyntaxException("Pattern references undefined symbol '" + ch + "'");
                }
                unused.remove(ch);
                out.set(x + width * y, ing);
            }
        }
        if (!unused.isEmpty()) {
            throw new JsonSyntaxException("Key defines unused symbols: " + unused);
        }
        return out;
    }
}
