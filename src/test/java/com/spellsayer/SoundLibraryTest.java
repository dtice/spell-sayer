package com.spellsayer;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.List;
import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import net.runelite.client.util.Filepath;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class SoundLibraryTest
{
	@Rule
	public TemporaryFolder folder = new TemporaryFolder();

	private Filepath root;
	private SoundLibrary library;

	@Before
	public void setUp()
	{
		root = Filepath.Unchecked.getRooted(folder.getRoot().toPath());
		library = new SoundLibrary(() -> root.join("library"));
	}

	private Filepath wav(String dir, int frames, int bits) throws Exception
	{
		root.join(dir).createDirectories();
		AudioFormat format = new AudioFormat(8000, bits, 1, true, false);
		byte[] data = new byte[frames * bits / 8];
		AudioSystem.write(new AudioInputStream(new ByteArrayInputStream(data), format, frames),
			AudioFileFormat.Type.WAVE, new File(new File(folder.getRoot(), dir), "sound.wav"));
		return root.join(dir, "sound.wav");
	}

	@Test
	public void startsEmpty() throws Exception
	{
		assertEquals(List.of(), library.list());
	}

	@Test
	public void addsWithoutReplacingOrDuplicating() throws Exception
	{
		assertEquals("sound.wav", library.add(wav("a", 100, 16)));
		assertEquals("sound.wav", library.add(wav("a", 100, 16)));
		assertEquals("sound (2).wav", library.add(wav("b", 200, 16)));
		assertEquals(List.of("sound (2).wav", "sound.wav"), library.list());
	}

	@Test
	public void rejectsUnplayableFiles() throws Exception
	{
		Filepath notAudio = root.join("fake.wav");
		notAudio.write("not audio");
		assertThrows(UnsupportedAudioFileException.class, () -> library.add(notAudio));
		Filepath highRes = wav("c", 100, 24);
		assertThrows(UnsupportedAudioFileException.class, () -> library.add(highRes));
		assertEquals(List.of(), library.list());
	}
}
