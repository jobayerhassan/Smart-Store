// One sample catalog for the offline preview and the optional Supabase seed.
const fs=require('fs'),path=require('path');
const root=path.resolve(__dirname,'..');
const groups=[
 ['food','Food','basket',['Fruits','Vegetables','Rice & Pulses','Dairy & Eggs','Bakery','Snacks','Beverages','Frozen']],
 ['baby','Baby Food & Care','baby',['Baby Food','Bath & Skincare','Baby Accessories']],
 ['diapers','Diapers','diaper',['Baby Diapers','Wipes']],
 ['cleaning','Home Cleaning','cleaning',['Laundry','Dish Cleaner','Cleaning Accessories']],
 ['pets','Pet Care','pet',['Cat Food','Dog Food','Pet Accessories']],
 ['beauty','Beauty & Health','beauty',['Skincare','Hair Care','Oral Care']],
 ['fashion','Fashion & Lifestyle','fashion',['Women','Men','Accessories']],
 ['kitchen','Home & Kitchen','kitchen',['Kitchenware','Storage','Home Essentials']],
 ['stationery','Stationery','stationery',['Writing & Drawing','Notebooks','Office Supplies']],
 ['toys','Toys & Sports','toys',['Toys','Sports']],
 ['gadgets','Gadgets','gadgets',['Audio','Charging','Accessories']]
];
const slug=s=>s.toLowerCase().replace(/[^a-z0-9]+/g,'-').replace(/-$/,'');
const subIcons={'Fruits':'apple','Vegetables':'carrot','Rice & Pulses':'rice','Dairy & Eggs':'eggs','Bakery':'bread','Snacks':'cookies','Beverages':'tea','Frozen':'fish','Wipes':'diaper','Dish Cleaner':'cleaning','Cat Food':'pet','Dog Food':'pet','Women':'fashion','Men':'fashion','Notebooks':'stationery'};
const categories=groups.flatMap(([id,name,icon,subs])=>[{id,name,icon,parent_id:''},...subs.map(s=>({id:id+'-'+slug(s),name:s,icon:subIcons[s]||icon,parent_id:id}))]);
const rows=[
['Apples','food','Fruits','Fresh Market','500 g',140,0,'apple'],['Bananas','food','Fruits','Fresh Market','4 pcs',36,45,'banana'],['Oranges','food','Fruits','Fresh Market','500 g',150,0,'orange'],['Tomatoes','food','Vegetables','Fresh Market','500 g',45,55,'tomato'],['Potatoes','food','Vegetables','Fresh Market','1 kg',50,60,'potato'],['Carrots','food','Vegetables','Fresh Market','500 g',70,0,'carrot'],['Miniket Rice','food','Rice & Pulses','Daily Pantry','5 kg',390,420,'rice'],['Red Lentils','food','Rice & Pulses','Daily Pantry','1 kg',130,0,'lentils'],['Farm Eggs','food','Dairy & Eggs','Fresh Farm','12 pcs',145,160,'eggs'],['Fresh Milk','food','Dairy & Eggs','Fresh Farm','1 L',95,0,'milk'],['Wholemeal Bread','food','Bakery','Morning Bake','400 g',85,0,'bread'],['Butter Cookies','food','Snacks','Daily Pantry','200 g',110,130,'cookies'],['Green Tea','food','Beverages','Daily Pantry','25 bags',180,0,'tea'],['Chicken Breast','food','Frozen','Fresh Farm','500 g',210,240,'chicken'],['Fish Fillet','food','Frozen','Fresh Farm','500 g',280,0,'fish'],['Cooking Oil','food','Rice & Pulses','Daily Pantry','1 L',190,205,'oil'],
['Baby Cereal','baby','Baby Food','Little Steps','250 g',320,350,'baby'],['Gentle Baby Wash','baby','Bath & Skincare','Little Steps','200 ml',240,0,'beauty'],['Feeding Bottle','baby','Baby Accessories','Little Steps','1 pc',190,220,'baby'],['Soft Baby Towel','baby','Baby Accessories','Little Steps','1 pc',350,0,'diaper'],
['Soft Diapers M','diapers','Baby Diapers','Little Steps','28 pcs',620,690,'diaper'],['Soft Diapers L','diapers','Baby Diapers','Little Steps','24 pcs',620,0,'diaper'],['Gentle Baby Wipes','diapers','Wipes','Little Steps','80 pcs',150,180,'diaper'],
['Surf Excel Detergent','cleaning','Laundry','Unilever','500 g',135,155,'cleaning'],['Vim Dishwash Liquid','cleaning','Dish Cleaner','Unilever','250 ml',90,110,'cleaning'],['Floor Cleaner','cleaning','Cleaning Accessories','Clean Home','500 ml',160,0,'cleaning'],['Microfiber Cloths','cleaning','Cleaning Accessories','Clean Home','3 pcs',120,150,'diaper'],
['Cat Food Tuna','pets','Cat Food','Happy Paws','400 g',280,310,'pet'],['Dog Food Chicken','pets','Dog Food','Happy Paws','1 kg',450,0,'pet'],['Pet Feeding Bowl','pets','Pet Accessories','Happy Paws','1 pc',180,0,'kitchen'],
['Dove Beauty Bar','beauty','Skincare','Unilever','100 g',110,130,'beauty'],['Sunsilk Shampoo','beauty','Hair Care','Unilever','180 ml',230,260,'beauty'],['Pepsodent Toothpaste','beauty','Oral Care','Unilever','100 g',105,120,'beauty'],['Gentle Moisturiser','beauty','Skincare','Care Studio','100 ml',280,0,'beauty'],
['Cotton Scarf','fashion','Women','Everyday Wear','1 pc',350,450,'fashion'],['Canvas Tote','fashion','Women','Everyday Wear','1 pc',390,0,'fashion'],['Cotton T-Shirt','fashion','Men','Everyday Wear','1 pc',490,590,'fashion'],['Compact Umbrella','fashion','Accessories','Everyday Wear','1 pc',420,0,'fashion'],
['Nonstick Frying Pan','kitchen','Kitchenware','Home Edit','24 cm',850,990,'kitchen'],['Food Storage Set','kitchen','Storage','Home Edit','3 pcs',390,450,'kitchen'],['Ceramic Mug','kitchen','Kitchenware','Home Edit','1 pc',190,0,'kitchen'],['Kitchen Towels','kitchen','Home Essentials','Home Edit','2 rolls',160,0,'diaper'],
['Colour Pencils','stationery','Writing & Drawing','Paper House','12 pcs',140,170,'stationery'],['Spiral Notebook','stationery','Notebooks','Paper House','120 pages',95,0,'stationery'],['Ballpoint Pens','stationery','Writing & Drawing','Paper House','5 pcs',60,75,'stationery'],['Desk Organiser','stationery','Office Supplies','Paper House','1 pc',220,0,'stationery'],
['Wooden Puzzle','toys','Toys','Play Day','1 set',250,300,'toys'],['Building Blocks','toys','Toys','Play Day','40 pcs',490,0,'toys'],['Football','toys','Sports','Play Day','Size 5',650,750,'toys'],['Skipping Rope','toys','Sports','Play Day','1 pc',180,0,'toys'],
['Wireless Earbuds','gadgets','Audio','Daily Tech','1 pair',1290,1490,'gadgets'],['USB-C Cable','gadgets','Charging','Daily Tech','1 m',190,0,'gadgets'],['Phone Stand','gadgets','Accessories','Daily Tech','1 pc',240,290,'gadgets'],['Wall Charger','gadgets','Charging','Daily Tech','20 W',650,0,'gadgets']
];
const products=rows.map((r,i)=>({id:i+1,name:r[0],category:r[1],subcategory:r[1]+'-'+slug(r[2]),brand:r[3],unit:r[4],price:r[5],old_price:r[6],icon:r[7],stock:30+i%20,image_url:'',active:true,sales:0,created_at:'2026-09-29T00:00:00Z'}));
const banners=[{id:'fresh',title:'Fresh picks.\nBetter days.',subtitle:'Your everyday essentials, thoughtfully picked.',category:'food',target:'',image_url:'',active:true},{id:'savings',title:'Small prices.\nBig smiles.',subtitle:'Find something good in today’s offers.',category:'',target:'offers',image_url:'',active:true},{id:'home',title:'A little care\nfor every home.',subtitle:'Discover cleaning, kitchen and daily care.',category:'cleaning',target:'',image_url:'',active:true}];
const catalog={categories,products,banners,settings:{shop_name:'Smart Store',support_email:'',support_phone:''}};
fs.mkdirSync(path.join(root,'android/app/src/main/assets'),{recursive:true});fs.mkdirSync(path.join(root,'backend/database'),{recursive:true});
for(const p of ['backend/database/catalog.json','android/app/src/main/assets/catalog.json'])fs.writeFileSync(path.join(root,p),JSON.stringify(catalog,null,2));
const q=s=>"'"+JSON.stringify(s).replace(/'/g,"''")+"'::jsonb";
let sql='-- Sample products and illustrative prices. Review before accepting real orders.\nbegin;\n';
for(const k of ['categories','banners','settings'])sql+=`insert into store_private.content(key,data) values('${k}',${q(catalog[k])}) on conflict(key) do nothing;\n`;
for(const p of products)sql+=`insert into store_private.catalog(id,data,price,stock,active) values(${p.id},${q(p)},${p.price},${p.stock},true) on conflict(id) do nothing;\n`;
sql+="select setval(pg_get_serial_sequence('store_private.catalog','id'),greatest(1,(select coalesce(max(id),0) from store_private.catalog)));\ncommit;\n";
fs.writeFileSync(path.join(root,'backend/database/002-catalog.sql'),sql);
const migrations=['001-schema.sql','002-catalog.sql','004-admin-allowlist.sql'];
const header='-- Smart Store complete database deployment.\n-- Generated from '+migrations.join(' + ')+'.';
const bundle=migrations.map(file=>fs.readFileSync(path.join(root,'backend/database',file),'utf8').replace(/\r\n/g,'\n').trimEnd());
fs.writeFileSync(path.join(root,'backend/database/000-DEPLOY-ALL.sql'),[header,...bundle].join('\n\n')+'\n');
console.log(products.length+' sample products, '+categories.length+' categories and deployment bundle generated.');
