// Deploy with JWT gateway checking OFF; this function validates the Supabase user token itself.
// GEMINI_API_KEY stays in Edge Function Secrets and is never shipped in the Android APK.
const json = (status: number, body: unknown) =>
  new Response(JSON.stringify(body), {status, headers: {'Content-Type':'application/json'}});

Deno.serve(async (request: Request) => {
  if (request.method !== 'POST') return json(405,{message:'Use POST.'});
  const auth=request.headers.get('Authorization')||'';
  if(!auth.startsWith('Bearer ')) return json(401,{message:'Please sign in.'});
  const base=Deno.env.get('SUPABASE_URL')!;
  const publicKey=Deno.env.get('STORE_PUBLISHABLE_KEY')||Deno.env.get('SUPABASE_ANON_KEY')!;
  const headers={apikey:publicKey,Authorization:auth,'Content-Type':'application/json'};
  try {
    const user=await fetch(base+'/auth/v1/user',{headers,signal:AbortSignal.timeout(10000)});
    if(!user.ok)return json(401,{message:'Please sign in again.'});
    const key=Deno.env.get('GEMINI_API_KEY');
    if(!key)return json(503,{message:'Shopping-list AI is not enabled.'});

    const length=Number(request.headers.get('content-length')||0);
    if(length>3600000)return json(413,{message:'Image is too large.'});
    const reader=request.body?.getReader();let size=0;const chunks:Uint8Array[]=[];
    if(!reader)return json(400,{message:'Image is required.'});
    while(true){const {done,value}=await reader.read();if(done)break;size+=value.length;if(size>3600000){await reader.cancel();return json(413,{message:'Image is too large.'});}chunks.push(value);}
    const bytes=new Uint8Array(size);let offset=0;for(const chunk of chunks){bytes.set(chunk,offset);offset+=chunk.length;}
    const body=JSON.parse(new TextDecoder().decode(bytes));
    const mime=typeof body.mime_type==='string'?body.mime_type:'image/jpeg';
    const data=typeof body.image_base64==='string'?body.image_base64:'';
    if(!/^image\/(jpeg|jpg|png|webp)$/i.test(mime)||!data||data.length>3400000)
      return json(400,{message:'Use a JPEG, PNG or WebP shopping-list image under 2.5 MB.'});

    const quota=await fetch(base+'/rest/v1/rpc/store_ai_quota',{method:'POST',headers,body:'{}',signal:AbortSignal.timeout(10000)});
    if(!quota.ok||await quota.json()!==true)return json(429,{message:'Daily AI scan allowance reached.'});

    const model=Deno.env.get('GEMINI_MODEL')||'gemini-3.5-flash-lite';
    const prompt=[
      'Read this grocery/shopping list image.',
      'Return ONLY the list items, one item per line, with quantity and unit when written.',
      'Do not explain, translate, invent, summarize, number, or add bullets.',
      'Preserve Bangla or English item names as written when possible.',
      'Examples of valid output: Rice 5 kg\\nMilk 2\\nডিম 12 pcs'
    ].join(' ');
    const response=await fetch(
      'https://generativelanguage.googleapis.com/v1beta/models/'+encodeURIComponent(model)+':generateContent',
      {
        method:'POST',
        headers:{'Content-Type':'application/json','x-goog-api-key':key},
        body:JSON.stringify({
          contents:[{role:'user',parts:[{text:prompt},{inlineData:{mimeType:mime,data}}]}],
          generationConfig:{maxOutputTokens:700,temperature:0.05}
        }),
        signal:AbortSignal.timeout(30000)
      }
    );
    if(!response.ok)return json(response.status===429?429:503,{message:'Could not read the shopping list right now.'});
    const result=await response.json();
    const text=(result.candidates?.[0]?.content?.parts||[]).map((p:any)=>p.text||'').join('').trim().slice(0,6000);
    return json(200,{text});
  } catch {
    return json(503,{message:'Could not read the shopping list. Please try again.'});
  }
});
