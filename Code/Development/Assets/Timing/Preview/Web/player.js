import {time} from './playback.js';

export class Player {
  constructor(audio, data, onPosition, onError) {
    this.audio=audio; this.duration=data.source.duration_ms; this.stopAt=null;
    audio.src=data.audio.url;
    audio.addEventListener('timeupdate',()=>{
      const position=Math.round(audio.currentTime*1000);
      if(this.stopAt!==null&&position>=this.stopAt){audio.pause();this.stopAt=null;}
      onPosition(position);
    });
    // A manual seek leaves bounded audition mode; it must not pause at an unrelated old endpoint.
    audio.addEventListener('seeking',()=>{if(this.seekTarget===null||Math.abs(audio.currentTime-this.seekTarget)>.05)this.stopAt=null;});
    audio.addEventListener('seeked',()=>{this.seekTarget=null;});
    audio.addEventListener('error',()=>onError('The provider recording could not be played. Check the connection and try loading the page again.'));
    audio.addEventListener('loadedmetadata',()=>{
      if(!Number.isFinite(audio.duration)||Math.abs(audio.duration*1000-this.duration)>150){
        audio.pause();audio.removeAttribute('src');audio.load();
        onError('The provider recording duration differs from the verified original. Playback is stopped; these timings must not be used with another recording.');
      }
    });
  }

  async play(start,end){
    if(!Number.isInteger(start)||!Number.isInteger(end)||!(0<=start&&start<end&&end<=this.duration))
      throw new Error('This interval is unresolved or invalid. Use the explicitly labelled published locating reference to find it.');
    this.audio.pause();this.seekTarget=start/1000;this.audio.currentTime=start/1000;this.stopAt=end;
    await this.audio.play();
    document.querySelector('#feedback').textContent=`Playing ${time(start)}–${time(end)}.`;
  }
}
