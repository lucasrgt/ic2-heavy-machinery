"""Import IC2 v1.00's Extractor sound; convert stereo to mono for native positional audio."""
import hashlib
import subprocess
import urllib.request
import zipfile
from paths import BUILD, LOCAL, ROOT, classpath, libraries

URL = 'https://wiki.industrial-craft.net/Downloadfiles/IndustrialCraft%C2%B2/IndustrialCraft%C2%B2_v1.00_Sound-Files.zip'
ARCHIVE_SHA = '7c3ee73ef20d1740862951d609d482770b50f0c392e2f274baeff97bd2b98194'
SOUND_SHA = '2fa1cc00cd60f49b5a35bbbf4dc029d839e09dd8e54315d89f84ac195c7549f4'
CONVERTER = '''import java.io.*;
import javax.sound.sampled.*;
import paulscode.sound.SoundBuffer;
import paulscode.sound.codecs.CodecJOrbis;
public final class ImportExtractorSound {
 public static void main(String[] args) throws Exception {
  CodecJOrbis codec=new CodecJOrbis();
  if(!codec.initialize(new File(args[0]).toURI().toURL())) throw new IOException("OGG decode failed");
  SoundBuffer source=codec.readAll(); codec.cleanup();
  AudioFormat f=source.audioFormat;
  if(f.getSampleSizeInBits()!=16 || f.isBigEndian()) throw new IOException("Unexpected source PCM format");
  int channels=f.getChannels(),frames=source.audioData.length/f.getFrameSize();
  byte[] mono=new byte[frames*2];
  for(int frame=0;frame<frames;frame++) {
   int sum=0;
   for(int channel=0;channel<channels;channel++) {
    int p=(frame*channels+channel)*2;
    sum+=(short)((source.audioData[p]&255)|((source.audioData[p+1]&255)<<8));
   }
   int sample=sum/channels; mono[frame*2]=(byte)sample; mono[frame*2+1]=(byte)(sample>>8);
  }
  AudioFormat output=new AudioFormat(f.getSampleRate(),16,1,true,false);
  try(AudioInputStream stream=new AudioInputStream(new ByteArrayInputStream(mono),output,frames)) {
   AudioSystem.write(stream,AudioFileFormat.Type.WAVE,new File(args[1]));
  }
 }
}'''


def export_sound():
    archive = LOCAL/'dependencies/ic2-v1.00-sounds.zip'
    archive.parent.mkdir(parents=True, exist_ok=True)
    if not archive.exists():
        archive.write_bytes(urllib.request.urlopen(URL, timeout=60).read())
    if hashlib.sha256(archive.read_bytes()).hexdigest() != ARCHIVE_SHA:
        raise RuntimeError('IC2 sound archive hash mismatch')
    with zipfile.ZipFile(archive) as source:
        sound = source.read('sound/machineExtractorLoop.ogg')
    if hashlib.sha256(sound).hexdigest() != SOUND_SHA:
        raise RuntimeError('IC2 Extractor sound hash mismatch')
    work = BUILD/'sound-import'; work.mkdir(parents=True, exist_ok=True)
    (work/'extractor.ogg').write_bytes(sound)
    java = work/'ImportExtractorSound.java'; java.write_text(CONVERTER)
    cp = classpath(libraries())
    subprocess.run(['javac','-cp',cp,'-d',str(work),str(java)],check=True)
    output = ROOT/'src/ic2heavymachinery/assets/fractionator/process.wav'
    subprocess.run(['java','-cp',classpath([work,*libraries()]),'ImportExtractorSound',str(work/'extractor.ogg'),str(output)],check=True)
    print('Imported original IC2 v1.00 Extractor loop as positional mono WAV')


if __name__ == '__main__':
    export_sound()
