package virtuoel.pehkui.server.command;

import java.text.DecimalFormat;
import java.util.Random;
import java.util.SortedSet;
import java.util.stream.Collectors;

import org.jetbrains.annotations.Nullable;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import it.unimi.dsi.fastutil.floats.Float2FloatFunction;
import net.minecraft.command.EntityDataObject;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.command.argument.NbtPathArgumentType;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraftforge.fml.loading.FMLLoader;
import virtuoel.pehkui.api.PehkuiConfig;
import virtuoel.pehkui.api.ScaleData;
import virtuoel.pehkui.api.ScaleModifier;
import virtuoel.pehkui.api.ScaleRegistries;
import virtuoel.pehkui.api.ScaleType;
import virtuoel.pehkui.api.ScaleTypes;
import virtuoel.pehkui.command.argument.ScaleEasingArgumentType;
import virtuoel.pehkui.command.argument.ScaleModifierArgumentType;
import virtuoel.pehkui.command.argument.ScaleOperationArgumentType;
import virtuoel.pehkui.command.argument.ScaleTypeArgumentType;
import virtuoel.pehkui.mixin.DataCommandInvoker;
import virtuoel.pehkui.util.CommandUtils;
import virtuoel.pehkui.util.I18nUtils;
import virtuoel.pehkui.util.PehkuiEntityExtensions;

public class LesserScaleCommand
{
	public static void register(final CommandDispatcher<ServerCommandSource> commandDispatcher)
	{
		if (FMLLoader.isProduction() && !PehkuiConfig.COMMON.enableCommands.get())
		{
			return;
		}
		
		final LiteralArgumentBuilder<ServerCommandSource> builder =
			CommandManager.literal("lesserscale")
			.requires(source -> source.hasPermissionLevel(0));
		
		registerOperation(builder);
		registerGet(builder);
		registerReset(builder);
		
		commandDispatcher.register(builder);
	}
	
	private static LiteralArgumentBuilder<ServerCommandSource> registerOperation(final LiteralArgumentBuilder<ServerCommandSource> builder)
	{
		builder
			.then(CommandManager.argument("operation", ScaleOperationArgumentType.operation())
				.then(CommandManager.argument("scale_type", ScaleTypeArgumentType.scaleType())
					.then(CommandManager.argument("value", FloatArgumentType.floatArg())
						.executes(context ->
						{
							final float scale = FloatArgumentType.getFloat(context, "value");
							final ScaleType type = ScaleTypeArgumentType.getScaleTypeArgument(context, "scale_type");
							
							final ScaleData data = type.getScaleData(context.getSource().getEntityOrThrow());
							final ScaleOperationArgumentType.Operation operation = ScaleOperationArgumentType.getOperation(context, "operation");
							
							data.setTargetScale((float) operation.apply(data.getTargetScale(), scale));
							
							return 1;
						})
					)
				)
				.then(CommandManager.argument("value", FloatArgumentType.floatArg())
					.executes(context ->
					{
						final float scale = FloatArgumentType.getFloat(context, "value");
						
						final ScaleData data = ScaleTypes.BASE.getScaleData(context.getSource().getEntityOrThrow());
						final ScaleOperationArgumentType.Operation operation = ScaleOperationArgumentType.getOperation(context, "operation");
						
						data.setTargetScale((float) operation.apply(data.getTargetScale(), scale));
						
						return 1;
					})
				)
			);
		
		return builder;
	}
	
	private static LiteralArgumentBuilder<ServerCommandSource> registerGet(final LiteralArgumentBuilder<ServerCommandSource> builder)
	{
		builder
			.then(CommandManager.literal("get")
				.then(CommandManager.argument("scale_type", ScaleTypeArgumentType.scaleType())
					.then(CommandManager.argument("scalingFactor", FloatArgumentType.floatArg())
						.executes(context ->
						{
							final ScaleType type = ScaleTypeArgumentType.getScaleTypeArgument(context, "scale_type");
							final float scale = type.getScaleData(context.getSource().getEntityOrThrow()).getBaseScale();
							final int scaled = (int) (scale * FloatArgumentType.getFloat(context, "scalingFactor"));
							CommandUtils.sendFeedback(context.getSource(), () -> scaleText(scale, scaled), false);
							
							return scaled;
						})
					)
					.executes(context ->
					{
						final ScaleType type = ScaleTypeArgumentType.getScaleTypeArgument(context, "scale_type");
						final float scale = type.getScaleData(context.getSource().getEntityOrThrow()).getBaseScale();
						CommandUtils.sendFeedback(context.getSource(), () -> scaleText(scale), false);
						
						return (int) scale;
					})
				)
				.then(CommandManager.argument("scalingFactor", FloatArgumentType.floatArg())
					.executes(context ->
					{
						final float scale = ScaleTypes.BASE.getScaleData(context.getSource().getEntityOrThrow()).getBaseScale();
						final int scaled = (int) (scale * FloatArgumentType.getFloat(context, "scalingFactor"));
						CommandUtils.sendFeedback(context.getSource(), () -> scaleText(scale, scaled), false);
						
						return scaled;
					})
				)
				.executes(context ->
				{
					final float scale = ScaleTypes.BASE.getScaleData(context.getSource().getEntityOrThrow()).getBaseScale();
					CommandUtils.sendFeedback(context.getSource(), () -> scaleText(scale), false);
					
					return (int) scale;
				})
			);
		
		return builder;
	}
	
	private static LiteralArgumentBuilder<ServerCommandSource> registerReset(final LiteralArgumentBuilder<ServerCommandSource> builder)
	{
		builder
			.then(CommandManager.literal("reset")
				.then(CommandManager.argument("scale_type", ScaleTypeArgumentType.scaleType())
					.executes(context ->
					{
						final ScaleType type = ScaleTypeArgumentType.getScaleTypeArgument(context, "scale_type");
						final ScaleData data = type.getScaleData(context.getSource().getEntityOrThrow());
						final Boolean persist = data.getPersistence();
						data.resetScale();
						data.setPersistence(persist);
						
						return 1;
					})
				)
				.executes(context ->
				{
					for (final ScaleType type : ScaleRegistries.SCALE_TYPES.values())
					{
						final ScaleData data = type.getScaleData(context.getSource().getEntityOrThrow());
						final Boolean persist = data.getPersistence();
						data.resetScale();
						data.setPersistence(persist);
					}
					
					return 1;
				})
			);
		
		return builder;
	}

	private static Text scaleText(float scale)
	{
		final long denominator = (long) (1.0F / scale);
		if (((long) scale) != 1L && Float.compare(scale, 1.0F / denominator) == 0)
		{
			return I18nUtils.translate("commands.pehkui.scale.get.fraction.message", "Scale: %s (1/%s)", format(scale), format(denominator));
		}
		
		return I18nUtils.translate("commands.pehkui.scale.get.message", "Scale: %s", format(scale));
	}
	
	private static Text scaleText(float scale, int multiplied)
	{
		final long denominator = (long) (1.0F / scale);
		if (((long) scale) != 1L && Float.compare(scale, 1.0F / denominator) == 0)
		{
			return I18nUtils.translate("commands.pehkui.scale.get.fraction.factor.message", "Scale: %s (1/%s) | (%s)", format(scale), format(denominator), format(multiplied));
		}
		
		return I18nUtils.translate("commands.pehkui.scale.get.factor.message", "Scale: %s | (%s)", format(scale), format(multiplied));
	}
	
	private static final DecimalFormat SCALE_FORMAT;

	static
	{
		SCALE_FORMAT = new DecimalFormat("#,##0");
		SCALE_FORMAT.setMaximumFractionDigits(340);
	}
	
	private static String format(int scale)
	{
		return SCALE_FORMAT.format(scale);
	}
	
	private static String format(long scale)
	{
		return SCALE_FORMAT.format(scale);
	}
	
	private static String format(float scale)
	{
		return SCALE_FORMAT.format(scale);
	}
}
