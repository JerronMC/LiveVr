self.exports={};self.module={exports:self.exports};
let ai;
(async()=>{importScripts('vision_cjs.js');const{FilesetResolver,HandLandmarker}=self.module.exports;
 const files=await FilesetResolver.forVisionTasks('./wasm');
 const make=delegate=>HandLandmarker.createFromOptions(files,{baseOptions:{modelAssetPath:'./hand.task',delegate},runningMode:'VIDEO',numHands:2,minHandDetectionConfidence:.4,minHandPresenceConfidence:.4,minTrackingConfidence:.4});
 ai=await make('GPU').catch(()=>make('CPU'));postMessage({ready:1})})().catch(e=>postMessage({err:e.message}));
onmessage=e=>{let r={landmarks:[],handedness:[]};try{r=ai.detectForVideo(e.data.img,e.data.t)}finally{e.data.img.close();postMessage({r:{landmarks:r.landmarks,handedness:r.handedness}})}};
