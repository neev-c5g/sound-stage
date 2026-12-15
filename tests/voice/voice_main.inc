static double rms_tone(unsigned rate, double f, double amp, int skip) {
  struct stream s; memset(&s,0,sizeof s); voice_coeffs(s.vc, rate); s.vrel=(float)exp(-1.0/(VOICE_REL_MS/1000.0*rate));
  int n=rate; int16_t in[48000], out[48000]; double si=0,so=0; int pk=0;
  for(int i=0;i<n;i++) in[i]=(int16_t)lrint(amp*32767*sin(2*M_PI*f*i/rate));
  voice_block(&s,in,out,n,1);
  for(int i=skip;i<n;i++){si+=(double)in[i]*in[i];so+=(double)out[i]*out[i]; if(abs(out[i])>pk)pk=abs(out[i]);}
  printf("%5u Hz rate, %6.0f Hz tone at %.2f: gain %+6.1f dB, out peak %d\n",rate,f,amp,10*log10(so/si),pk);
  return 10*log10(so/si);
}
int main(void){
  int bad=0;
  bad|= rms_tone(24000,60,0.3,4000) > -12;      // deep bass well cut
  bad|= fabs(rms_tone(24000,1000,0.3,4000)) > 0.5; // speech band untouched
  bad|= rms_tone(24000,11000,0.3,4000) > -6;     // top end cut
  bad|= fabs(rms_tone(16000,1000,0.3,4000)) > 0.5;
  bad|= rms_tone(16000,7500,0.3,4000) > -3;
  rms_tone(24000,1000,1.0,4000);                  // full scale: peaks held under -3 dBFS
  struct stream s; memset(&s,0,sizeof s); voice_coeffs(s.vc,24000); s.vrel=0.99f;
  int16_t in[24000],out[24000]; int pk=0; for(int i=0;i<24000;i++) in[i]=(int16_t)lrint(32767*sin(2*M_PI*1000*i/24000.0));
  voice_block(&s,in,out,24000,1); for(int i=0;i<24000;i++) if(abs(out[i])>pk)pk=abs(out[i]);
  bad|= pk>23200; printf("limiter peak %d (ceiling 23197)\n",pk);
  puts(bad?"FAIL":"ok"); return bad;
}
