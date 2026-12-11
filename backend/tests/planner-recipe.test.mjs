import assert from 'node:assert/strict';
let handler;
const env={SUPABASE_URL:'https://test.supabase.co',STORE_PUBLISHABLE_KEY:'public-test',GEMINI_API_KEY:'test-secret',GEMINI_MODEL:'test-model'};
globalThis.Deno={env:{get:n=>env[n]},serve:fn=>{handler=fn;}};
await import('../functions/smart-assistant/index.ts');
let providerCalls=0,allowQuota=true,authOk=true,mode='valid',promptBody;
globalThis.fetch=async(url,options={})=>{
  if(url.endsWith('/auth/v1/user'))return new Response('{}',{status:authOk?200:401});
  if(url.endsWith('store_ai_quota'))return Response.json(allowQuota);
  if(url.endsWith('store_snapshot'))return Response.json({profile:{email:'PRIVATE'},products:[{name:'Rice',unit:'5 kg',price:390,stock:2,active:true}]});
  if(url.includes('generativelanguage.googleapis.com')){
    providerCalls++;promptBody=JSON.parse(options.body);
    const reply=mode==='valid'?JSON.stringify({ingredients:[{name:'rice',amount:100,unit:'g'},{name:'egg',amount:1,unit:'pc'}]}):mode==='bad'?JSON.stringify({ingredients:[{name:'rice',amount:-1,unit:'kg'}]}):'Try rice.';
    return Response.json({candidates:[{content:{parts:[{text:reply}]}}]});
  }
  throw new Error('unexpected request');
};
const send=async(input)=>handler(new Request('https://test/functions/v1/smart-assistant',{method:'POST',headers:{Authorization:'Bearer test','Content-Type':'application/json'},body:JSON.stringify(input)}));
let r=await send({message:'recipe',mode:'recipe',dish:'Kacchi Biryani'});
assert.equal((await r.json()).ingredients.length,2);assert.equal(promptBody.generationConfig.responseMimeType,'application/json');assert.ok(!JSON.stringify(promptBody).includes('PRIVATE'));assert.ok(promptBody.generationConfig.responseJsonSchema);console.log('PASS valid structured recipe, no private profile');
mode='bad';r=await send({message:'recipe',mode:'recipe',dish:'Kacchi'});assert.match((await r.json()).reply,/valid recipe/);console.log('PASS invalid AI quantity/unit rejected');
let before=providerCalls;allowQuota=false;r=await send({message:'recipe',mode:'recipe',dish:'Kacchi'});assert.match((await r.json()).reply,/allowance/);assert.equal(providerCalls,before);console.log('PASS quota prevents recipe request');
allowQuota=true;authOk=false;r=await send({message:'recipe',mode:'recipe',dish:'Kacchi'});assert.equal(r.status,401);assert.equal(providerCalls,before);console.log('PASS recipe auth required');
authOk=true;mode='normal';r=await send({message:'shopping help'});assert.equal((await r.json()).reply,'Try rice.');assert.equal(promptBody.generationConfig.responseMimeType,undefined);assert.ok(JSON.stringify(promptBody).includes('Rice'));assert.ok(!JSON.stringify(promptBody).includes('PRIVATE'));console.log('PASS existing assistant reply preserved');
