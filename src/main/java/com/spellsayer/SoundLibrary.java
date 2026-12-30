package com.spellsayer;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.UnsupportedAudioFileException;
import net.runelite.client.util.Filepath;

/**
 * The user's sound files. They are copied into the plugin's directory when added, so they
 * keep working if the original is moved. Does disk IO, so don't use on the client thread.
 */
class SoundLibrary
{
	private static final String EXTENSION = ".wav";

	interface DirectorySupplier
	{
		Filepath get() throws IOException;
	}

	private final DirectorySupplier directory;

	SoundLibrary(DirectorySupplier directory)
	{
		this.directory = directory;
	}

	private Filepath directory() throws IOException
	{
		Filepath dir = directory.get();
		dir.createDirectories();
		return dir;
	}

	List<String> list() throws IOException
	{
		try (Stream<Filepath> files = directory().walk(1))
		{
			return files.filter(Filepath::isFile)
				.map(Filepath::getFileName)
				.filter(name -> name.toLowerCase(Locale.ROOT).endsWith(EXTENSION))
				.sorted(String.CASE_INSENSITIVE_ORDER)
				.collect(Collectors.toList());
		}
	}

	Filepath get(String name) throws IOException
	{
		return directory().joinSegment(name);
	}

	/**
	 * Copies a file into the library, without replacing a different sound of the same name.
	 *
	 * @return the name of the sound in the library
	 */
	String add(Filepath source) throws IOException, UnsupportedAudioFileException
	{
		String fileName = source.getFileName();
		if (!fileName.toLowerCase(Locale.ROOT).endsWith(EXTENSION))
		{
			throw new UnsupportedAudioFileException("Not a .wav file");
		}
		checkPlayable(source);

		byte[] content = read(source);
		String base = fileName.substring(0, fileName.length() - EXTENSION.length());
		String name = fileName;
		for (int i = 2; ; i++)
		{
			Filepath target = get(name);
			if (!target.exists())
			{
				target.write(content);
				return name;
			}
			if (target.isFile() && Arrays.equals(content, read(target)))
			{
				return name;
			}
			name = base + " (" + i + ")" + EXTENSION;
		}
	}

	private static void checkPlayable(Filepath file) throws IOException, UnsupportedAudioFileException
	{
		try (AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(file.openInputStream())))
		{
			AudioFormat format = audio.getFormat();
			boolean pcm = AudioFormat.Encoding.PCM_SIGNED.equals(format.getEncoding())
				|| AudioFormat.Encoding.PCM_UNSIGNED.equals(format.getEncoding());
			if (!pcm || format.getSampleSizeInBits() > 16)
			{
				throw new UnsupportedAudioFileException("Unsupported format: " + format);
			}
		}
	}

	private static byte[] read(Filepath file) throws IOException
	{
		try (InputStream in = file.openInputStream())
		{
			return in.readAllBytes();
		}
	}
}
