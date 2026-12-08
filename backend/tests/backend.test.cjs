/* Run: node backend/tests/backend.test.cjs after installing PGlite in .tools/backend-test. */
const fs=require('fs'),path=require('path'),assert=require('node:assert/strict');
const {PGlite}=require('../../.tools/backend-test/node_modules/@electric-sql/pglite');
(async()=>{
 const db=new PGlite();let checks=0;const pass=n=>{checks++;console.log('PASS '+n);};
 await db.exec(`create role anon;create role authenticated;create schema auth;create schema storage;
 create table auth.users(id uuid primary key,email text,raw_user_meta_data jsonb default '{}',email_confirmed_at timestamptz);
 create function auth.uid() returns uuid language sql as $$ select nullif(current_setting('request.jwt.claim.sub',true),'')::uuid $$;
 grant usage on schema auth to authenticated,anon;grant execute on function auth.uid() to authenticated,anon;
 create table storage.buckets(id text primary key,name text,public boolean,file_size_limit bigint,allowed_mime_types text[]);
 create table storage.objects(id uuid,bucket_id text);alter table storage.objects enable row level security;`);
 for(const file of ['001-schema.sql','002-catalog.sql'])await db.exec(fs.readFileSync(path.join(__dirname,'..','database',file),'utf8'));
 // Re-running migrations must preserve stored catalog data and permissions.
 await db.exec(fs.readFileSync(path.join(__dirname,'..','database','001-schema.sql'),'utf8'));pass('schema applies and is repeatable');
 const owner='00000000-0000-0000-0000-000000000001',alice='00000000-0000-0000-0000-000000000002',bob='00000000-0000-0000-0000-000000000003';
 await db.query(`insert into auth.users(id,email,raw_user_meta_data,email_confirmed_at) values($1,'owner@test.local','{"name":"Owner"}',now()),($2,'alice@test.local','{"name":"Alice","role":"ADMIN"}',now()),($3,'bob@test.local','{"name":"Bob"}',now())`,[owner,alice,bob]);
 await db.query('insert into store_private.owner(user_id) values($1)',[owner]);
 async function as(uid){await db.exec('reset role');await db.query("select set_config('request.jwt.claim.sub',$1,false)",[uid||'']);await db.exec('set role '+(uid?'authenticated':'anon'));}
 async function rpc(action,payload){return (await db.query('select public.store_mutate($1,$2::jsonb) as result',[action,JSON.stringify(payload)])).rows[0].result;}
 async function snapshot(){return (await db.query('select public.store_snapshot() as result')).rows[0].result;}
 async function rejected(fn,match){let rejected=false;try{await fn();}catch(e){rejected=true;if(match)assert.match(e.message,match);}assert.equal(rejected,true);}
 await as(null);await rejected(snapshot);pass('anonymous snapshot rejected');
 await as(alice);let s=await snapshot();assert.equal(s.profile.role,'CUSTOMER');assert.equal(s.products.length,54);pass('signup role metadata cannot grant admin');
 await rejected(()=>db.query('select * from store_private.accounts'));await rejected(()=>rpc('admin.settings.save',{shop_name:'Intruder'}),/Owner access/);pass('private tables and admin mutations denied to customer');
 await rpc('address.save',{id:'home-a',label:'Home',name:'Alice',phone:'01700000000',address:'House 12, Test Road',district:'Dhaka',area:'Mirpur'});
 await rpc('cart.set',{product_id:1,quantity:2});await rpc('wishlist.toggle',{product_id:2});
 await as(bob);s=await snapshot();assert.equal(s.cart.length,0);assert.equal(s.addresses.length,0);assert.equal(s.wishlist.length,0);pass('account data isolated');
 await rpc('address.save',{id:'home-b',label:'Office',name:'Bob',phone:'01700000001',address:'House 20, Test Road',district:'Dhaka',area:'Dhanmondi'});
 await as(alice);await rejected(()=>rpc('order.place',{address_id:'home-b',idempotency_key:'10000000-0000-0000-0000-000000000001'}),/saved delivery address/);pass('cannot checkout with another customer address');
 const request='10000000-0000-0000-0000-000000000002';let order=await rpc('order.place',{address_id:'home-a',idempotency_key:request,total:1});s=await snapshot();assert.equal(s.orders[0].total,280);assert.equal(s.products.find(p=>p.id===1).stock,28);assert.equal(s.cart.length,0);pass('checkout ignores client price and decrements stock');
 assert.equal((await rpc('order.place',{address_id:'home-a',idempotency_key:request})).order_id,order.order_id);s=await snapshot();assert.equal(s.orders.length,1);assert.equal(s.products.find(p=>p.id===1).stock,28);pass('retry does not double-order or double-deduct stock');
 await as(bob);await rejected(()=>rpc('order.cancel',{id:order.order_id}),/not found/);assert.equal((await snapshot()).orders.length,0);pass('customer cannot read or cancel another order');
 await as(alice);await rpc('order.cancel',{id:order.order_id});await rpc('order.cancel',{id:order.order_id});s=await snapshot();assert.equal(s.products.find(p=>p.id===1).stock,30);pass('cancel returns stock once');
 await rejected(()=>rpc('cart.set',{product_id:1,quantity:-2}));await rejected(()=>rpc('cart.set',{product_id:1,quantity:999}));pass('invalid quantities rejected');
 await rpc('cart.set',{product_id:1,quantity:30});await rpc('cart.set',{product_id:2,quantity:1});await as(owner);await snapshot();
 const product=(await snapshot()).products.find(p=>p.id===2);await rpc('admin.product.save',{...product,stock:0});await as(alice);
 await rejected(()=>rpc('order.place',{address_id:'home-a',idempotency_key:'10000000-0000-0000-0000-000000000003'}),/out of stock/);s=await snapshot();assert.equal(s.products.find(p=>p.id===1).stock,30);assert.equal(s.cart.length,2);pass('failed checkout rolls back all earlier stock deductions');
 await rpc('cart.set',{product_id:2,quantity:0});let newer=await rpc('order.place',{address_id:'home-a',idempotency_key:'10000000-0000-0000-0000-000000000004'});await as(owner);s=await snapshot();assert.equal(s.profile.role,'ADMIN');assert.equal(s.orders.length,2);
 await rejected(()=>rpc('admin.order.status',{id:newer.order_id,status:'DELIVERED'}),/Invalid/);for(const status of ['CONFIRMED','PACKING','OUT_FOR_DELIVERY','DELIVERED'])await rpc('admin.order.status',{id:newer.order_id,status});await rejected(()=>rpc('order.cancel',{id:newer.order_id}),/no longer/);assert.equal((await snapshot()).report.revenue,4200);pass('owner order state machine and delivered revenue');
 await rpc('admin.banner.save',{title:'A real offer',subtitle:'Test',category:'food',active:true});assert.equal((await snapshot()).banners.length,4);await rpc('admin.settings.save',{shop_name:'Smart Store',support_email:'support@example.test',support_phone:'0123456789'});await as(bob);assert.equal((await snapshot()).settings.support_email,'support@example.test');pass('admin changes visible to another account');
 for(let i=0;i<10;i++)assert.equal((await db.query('select public.store_ai_quota() as ok')).rows[0].ok,true);assert.equal((await db.query('select public.store_ai_quota() as ok')).rows[0].ok,false);pass('AI daily customer limit enforced server-side');
 await rejected(()=>rpc('admin.product.save',{id:0,name:'Exploit',price:1,stock:1,category:'food'}));pass('customer cannot write products');
 await db.close();console.log(`${checks} backend checks passed.`);
})().catch(e=>{console.error(e);process.exit(1);});
