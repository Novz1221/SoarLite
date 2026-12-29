package com.soarclient.management.mod.impl.player;

import com.soarclient.management.mod.Mod;
import com.soarclient.management.mod.ModCategory;
import com.soarclient.management.mod.settings.impl.BooleanSetting;
import com.soarclient.skia.font.Icon;

public class OldAnimationsMod extends Mod {

	private static OldAnimationsMod instance;
	private BooleanSetting oldPvPSoundsSetting = new BooleanSetting("setting.oldpvpsounds",
			"setting.oldpvpsounds.description", Icon.SPEAKER, this, true);
	private BooleanSetting disableHeartFlashSetting = new BooleanSetting("setting.disableheartflash",
			"setting.disableheartflash.description", Icon.HEART_BROKEN, this, true);
	private BooleanSetting oldBowSetting = new BooleanSetting("setting.oldbow",
			"setting.oldbow.description", Icon.AZM, this, false);
	private BooleanSetting oldRodSetting = new BooleanSetting("setting.oldrod",
			"setting.oldrod.description", Icon.PHISHING, this, false);

	public OldAnimationsMod() {
		super("mod.oldanimations.name", "mod.oldanimations.description", Icon.ANIMATION, ModCategory.PLAYER);

		instance = this;
	}

	public static OldAnimationsMod getInstance() {
		return instance;
	}

	public boolean isOldPvPSounds() {
		return oldPvPSoundsSetting.isEnabled();
	}
	
	public boolean isDisableHeartFlash() {
		return disableHeartFlashSetting.isEnabled();
	}
	
	public boolean isOldRod() {
		return oldRodSetting.isEnabled();
	}
	
	public boolean isOldBow() {
		return oldBowSetting.isEnabled();
	}
}
