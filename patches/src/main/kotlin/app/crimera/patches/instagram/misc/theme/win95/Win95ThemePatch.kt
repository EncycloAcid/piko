/*
 * Copyright (C) 2026 piko <https://github.com/crimera/piko>
 *
 * See the included NOTICE file for GPLv3 §7(b) terms that apply to this code.
 */

package app.crimera.patches.instagram.misc.theme.win95

import app.crimera.patches.instagram.misc.customise.font.customFontPatch
import app.crimera.patches.instagram.misc.extension.hooks.instagramInitHook
import app.crimera.patches.instagram.misc.extension.sharedExtensionPatch
import app.crimera.patches.instagram.utils.Constants.COMPATIBILITY_INSTAGRAM
import app.crimera.patches.instagram.misc.theme.CurrentSystemUiModeFingerprint
import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.BytecodePatchContext
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.ResourcePatchContext
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.resourcePatch
import app.morphe.util.ResourceGroup
import app.morphe.util.copyResources
import app.morphe.util.indexOfFirstInstruction
import app.morphe.util.registersUsed
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.Instruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import java.util.logging.Logger
import org.w3c.dom.Element

private const val WIN95_DESCRIPTOR = "Lapp/morphe/extension/instagram/theme/win95/Win95;"

private const val SILVER = "#ffc0c0c0"
private const val LIGHT = "#ffdfdfdf"
private const val DARK = "#ff808080"
private const val SHADOW_TEXT = "#ff404040"
private const val BLACK = "#ff000000"
private const val NAVY = "#ff000080"
private const val TEAL = "#ff008080"

/**
 * Instagram's semantic color roles mapped to the Windows 95 palette. The same values go
 * into every qualifier (light, dark, API levels) so the skin looks the same in either mode.
 */
private val win95Colors =
    mapOf(
        // Surfaces
        "igds_primary_background" to SILVER,
        "igds_secondary_background" to SILVER,
        "igds_elevated_background" to SILVER,
        "igds_elevated_highlight_background" to LIGHT,
        "igds_context_menu_background_color" to SILVER,
        "igds_creation_menu_background" to SILVER,
        "basel_bottom_sheet_background_color" to SILVER,
        "background_floating_material_light" to SILVER,
        "background_floating_material_dark" to SILVER,
        "abc_decor_view_status_guard_light" to SILVER,
        "abc_decor_view_status_guard" to SILVER,
        // Lines
        "igds_separator" to DARK,
        "igds_elevated_separator" to DARK,
        "igds_stroke" to DARK,
        // Text and icons
        "igds_primary_text" to BLACK,
        "igds_primary_icon" to BLACK,
        "igds_secondary_text" to SHADOW_TEXT,
        "igds_secondary_icon" to SHADOW_TEXT,
        // Accents: title-bar navy instead of Instagram blue
        "igds_primary_button" to NAVY,
        "igds_link" to NAVY,
        "badge_color" to NAVY,
        "fds_blue_60" to NAVY,
        "material_selected_track" to NAVY,
        // Launch screen is the desktop
        "ig_splash_screen_background" to TEAL,
    )

private val win95ResourcePatch =
    resourcePatch {
        execute {
            // Pixelify Sans (SIL Open Font License 1.1), installed as the custom font at start.
            copyResources("instagram/win95", ResourceGroup("raw", "piko_win95_font.ttf"))

            val changed = applyWin95Colors()
            if (changed == 0) {
                throw PatchException("Windows 95 theme: none of Instagram's color roles were found")
            }
        }
    }

/** Overrides each role wherever Instagram defines it as a plain color. Returns the edit count. */
private fun ResourcePatchContext.applyWin95Colors(): Int {
    val resDir = get("res")
    val valueDirs =
        resDir.listFiles { file -> file.isDirectory && file.name.startsWith("values") }
            ?.filter { it.resolve("colors.xml").exists() }
            .orEmpty()

    var changed = 0
    for (dir in valueDirs) {
        document("res/${dir.name}/colors.xml").use { document ->
            val colors = document.getElementsByTagName("color")
            for (index in 0 until colors.length) {
                val color = colors.item(index) as? Element ?: continue
                val value = win95Colors[color.getAttribute("name")] ?: continue
                color.textContent = value
                changed++
            }
        }
    }
    return changed
}

/**
 * With Instagram's dark mode set to "System default", make it follow light mode. Skipped with
 * a warning if the method is not found; Instagram's own setting still works then.
 */
private fun BytecodePatchContext.forceLightSystemMode() {
    val logger = Logger.getLogger("Win95ThemePatch")
    val method =
        CurrentSystemUiModeFingerprint.matchAll(0..Int.MAX_VALUE).singleOrNull()?.method
            ?: return logger.warning("System ui mode method not found; not forcing light mode")
    val returns =
        method.instructions.mapIndexedNotNull { index, instruction ->
            if (instruction.opcode == Opcode.RETURN) index else null
        }
    val returnIndex =
        returns.singleOrNull()
            ?: return logger.warning("System ui mode method has ${returns.size} returns; not forcing light mode")
    val register = (method.getInstruction(returnIndex) as? OneRegisterInstruction)?.registerA
    if (register == null || register !in 0..0xf) {
        return logger.warning("Unexpected system ui mode return register; not forcing light mode")
    }
    method.addInstructions(
        returnIndex,
        """
        invoke-static {v$register}, $WIN95_DESCRIPTOR->forceLightNightMask(I)I
        move-result v$register
        """.trimIndent(),
    )
}

private fun Instruction.isDrawOvalCall(): Boolean {
    val reference = (this as? ReferenceInstruction)?.reference as? MethodReference ?: return false
    return opcode == Opcode.INVOKE_VIRTUAL &&
        reference.definingClass == "Landroid/graphics/Canvas;" &&
        reference.name == "drawOval" &&
        reference.parameterTypes.map(CharSequence::toString) ==
        listOf("Landroid/graphics/RectF;", "Landroid/graphics/Paint;")
}

/**
 * Instagram's round photo drawable (CircularImageView's image): it keeps the whole picture as a
 * bitmap and paints it through an oval. Found by shape, as its name is obfuscated.
 */
private object RoundPhotoDrawableFingerprint : Fingerprint(
    name = "draw",
    returnType = "V",
    parameters = listOf("Landroid/graphics/Canvas;"),
    custom = { method, classDef ->
        classDef.superclass == "Landroid/graphics/drawable/Drawable;" &&
            classDef.fields.any { it.type == "Landroid/graphics/Bitmap;" } &&
            method.implementation?.instructions?.any { it.isDrawOvalCall() } == true
    },
)

/** Compose's CornerBasedShape.createOutline, found by its own error message. */
private object ComposeCornerShapeFingerprint : Fingerprint(
    strings = listOf("Corner size in Px can't be negative(topStart = "),
)

/** Profile pictures drawn square: the oval the photo is painted through becomes a rectangle. */
private fun BytecodePatchContext.squareRoundPhotos(logger: Logger) {
    val matches = RoundPhotoDrawableFingerprint.matchAll(0..Int.MAX_VALUE)
    if (matches.isEmpty()) return logger.warning("Round photo drawable not found; profile pictures stay round")
    for (match in matches) {
        val method = match.method
        val calls = method.instructions.withIndex()
            .filter { (_, instruction) -> instruction.isDrawOvalCall() }
            .map { it.index }
        for (index in calls) {
            val call = method.getInstruction(index) as FiveRegisterInstruction
            method.replaceInstruction(
                index,
                "invoke-static {v${call.registerC}, v${call.registerD}, v${call.registerE}}, " +
                    "$WIN95_DESCRIPTOR->drawRoundPhoto(Landroid/graphics/Canvas;Landroid/graphics/RectF;Landroid/graphics/Paint;)V",
            )
        }
    }
}

/**
 * Compose's rounded shapes (circles, pills, rounded cards and sheet tops: the DM inbox and other
 * Compose screens) pass each corner radius through the extension, which makes them square.
 */
private fun BytecodePatchContext.squareComposeShapes(logger: Logger) {
    val matches = ComposeCornerShapeFingerprint.matchAll(0..Int.MAX_VALUE)
    if (matches.isEmpty()) return logger.warning("Compose corner shape not found; Compose screens stay round")
    for (match in matches) {
        val method = match.method
        // The call that builds the outline from the four radii: (layout direction, F, F, F, F, size).
        val index = method.instructions.withIndex().singleOrNull { (_, instruction) ->
            val reference = (instruction as? ReferenceInstruction)?.reference as? MethodReference
            val parameters = reference?.parameterTypes?.map(CharSequence::toString)
            instruction.opcode == Opcode.INVOKE_VIRTUAL_RANGE &&
                reference?.definingClass == method.definingClass &&
                parameters != null && parameters.size == 6 &&
                parameters.subList(1, 5).all { it == "F" } && parameters[5] == "J"
        }?.index
        if (index == null) {
            logger.warning("Compose corner shape outline call not found in ${method.definingClass}")
            continue
        }
        val start = (method.getInstruction(index) as RegisterRangeInstruction).startRegister
        // Registers: this, layout direction, then the four radii.
        val smali = (start + 2..start + 5).joinToString("\n") { register ->
            "invoke-static/range {v$register .. v$register}, $WIN95_DESCRIPTOR->squareCorner(F)F\n" +
                "move-result v$register"
        }
        method.addInstructions(index, smali)
    }
}

@Suppress("unused")
val win95ThemePatch =
    bytecodePatch(
        name = "Windows 95 theme",
        description =
            "Turns Instagram into \"Instagram.exe\": a Windows 95 window with a title bar, " +
                "File/Edit/View/Options/Help menus, a pixel font, a desktop-colored status bar, silver " +
                "surfaces and beveled tab buttons. Turn off the \"Theme\" patch when using this.",
        default = false,
    ) {
        compatibleWith(COMPATIBILITY_INSTAGRAM)

        // The custom font patch draws every text in the app with the bundled pixel font.
        dependsOn(sharedExtensionPatch, win95ResourcePatch, customFontPatch)

        execute {
            instagramInitHook.fingerprint.method.apply {
                val invokeSuperIndex = indexOfFirstInstruction(Opcode.INVOKE_SUPER)
                if (invokeSuperIndex < 0) {
                    throw PatchException("InstagramAppShell.onCreate has no invoke-super instruction")
                }
                val contextRegister =
                    getInstruction(invokeSuperIndex).registersUsed.firstOrNull()
                        ?: throw PatchException("InstagramAppShell.onCreate invoke-super has no register")

                addInstruction(
                    invokeSuperIndex + 1,
                    "invoke-static {v$contextRegister}, $WIN95_DESCRIPTOR->install(Landroid/content/Context;)V",
                )
            }

            forceLightSystemMode()

            // Square shapes are looks only: if Instagram changed, skip them and keep the rest.
            val logger = Logger.getLogger("Win95ThemePatch")
            runCatching { squareRoundPhotos(logger) }
                .onFailure { logger.warning("Could not square profile pictures: $it") }
            runCatching { squareComposeShapes(logger) }
                .onFailure { logger.warning("Could not square Compose shapes: $it") }
        }
    }
