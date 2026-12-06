package kr.neev.soundstage;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
public class WidthGateTest {
 public static void main(String[] args) {
  EqSettings s = new EqSettings(); s.width=300; s.monoHz=80;
  int old = ByteBuffer.wrap(s.toParam(5, true, Engine.widthLimit(0x32B))).order(ByteOrder.LITTLE_ENDIAN).getInt((19+4*EqSettings.NX)*4);
  int fresh = ByteBuffer.wrap(s.toParam(5, true, Engine.widthLimit(0x32C))).order(ByteOrder.LITTLE_ENDIAN).getInt((19+4*EqSettings.NX)*4);
  int latest = ByteBuffer.wrap(s.toParam(5, true, Engine.widthLimit(0x32D))).order(ByteOrder.LITTLE_ENDIAN).getInt((19+4*EqSettings.NX)*4);
  if(old!=150 || fresh!=300 || latest!=300 || s.width!=300 || !Engine.restLib(0x32B) || !Engine.restLib(0x32C) || !Engine.restLib(0x32D)) throw new AssertionError(old + "/" + fresh);
  System.out.println("old filter capped at 150, new filter gets 300, stored setting preserved");
 }
}
