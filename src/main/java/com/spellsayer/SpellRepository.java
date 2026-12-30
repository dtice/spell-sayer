package com.spellsayer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import net.runelite.api.Client;
import net.runelite.api.EnumComposition;
import net.runelite.api.EnumID;
import net.runelite.api.ItemComposition;
import net.runelite.api.ParamID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.util.Text;

/**
 * The spells in every spellbook, read from the game cache. Client thread only.
 */
@Singleton
class SpellRepository
{
	/**
	 * Maps {@link VarbitID#AUTOCAST_SPELL} to a spell object. Not in {@link EnumID}.
	 */
	private static final int AUTOCAST_SPELLS_ENUM = 1986;

	private final Client client;
	private final Map<Integer, String> spellsByComponent = new HashMap<>();

	@Inject
	SpellRepository(Client client)
	{
		this.client = client;
	}

	void load()
	{
		List<Integer> spellbooks = new ArrayList<>(values(client.getEnum(EnumID.SPELLBOOKS)));
		// Pages nested in a spellbook, eg. jewellery enchantments
		for (int sublist : values(client.getEnum(EnumID.SPELLBOOKS_SUB)))
		{
			spellbooks.addAll(values(client.getEnum(sublist)));
		}

		spellsByComponent.clear();
		for (int spellbook : spellbooks)
		{
			for (int spellId : values(client.getEnum(spellbook)))
			{
				ItemComposition spell = client.getItemDefinition(spellId);
				String name = Text.removeTags(spell.getStringValue(ParamID.SPELL_NAME));
				if (isDetectable(name))
				{
					spellsByComponent.put(spell.getIntValue(ParamID.SPELL_BUTTON), name);
				}
			}
		}
	}

	Collection<String> getNames()
	{
		return new TreeSet<>(spellsByComponent.values());
	}

	@Nullable
	String getByComponent(int componentId)
	{
		return spellsByComponent.get(componentId);
	}

	@Nullable
	String getAutocast()
	{
		int autocast = client.getVarbitValue(VarbitID.AUTOCAST_SPELL);
		if (client.getVarbitValue(VarbitID.AUTOCAST_SET) == 0 || autocast == 0)
		{
			return null;
		}

		int spellId = client.getEnum(AUTOCAST_SPELLS_ENUM).getIntValue(autocast);
		return spellId < 0 ? null : Text.removeTags(client.getItemDefinition(spellId).getStringValue(ParamID.SPELL_NAME));
	}

	/**
	 * Excludes teleports which give no xp, and buttons which only change page.
	 */
	static boolean isDetectable(String name)
	{
		return !name.isEmpty()
			&& !name.endsWith("Home Teleport")
			&& !name.equals("Minigame Teleport")
			&& !name.equals("Jewellery Enchantments")
			&& !name.equals("Back");
	}

	private static List<Integer> values(EnumComposition e)
	{
		List<Integer> values = new ArrayList<>();
		if (e.size() > 0)
		{
			for (int value : e.getIntVals())
			{
				values.add(value);
			}
		}
		return values;
	}
}
