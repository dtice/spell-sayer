package com.spellsayer;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;
import net.runelite.client.config.Units;

@ConfigGroup(SpellSayerConfig.GROUP)
public interface SpellSayerConfig extends Config
{
	String GROUP = "spell-sayer";

	@ConfigItem(
		keyName = "volume",
		name = "Volume",
		description = "How loud to play sounds. Choose spells and sounds in the Spell Sayer sidebar panel."
	)
	@Range(max = 100)
	@Units(Units.PERCENT)
	default int volume()
	{
		return 50;
	}
}
