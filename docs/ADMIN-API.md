# Admin operations API v1

Prepared migration: `backend/database/010-admin-operations.sql`. Run manually after the existing schema; no live changes have been applied.

Both RPCs require a current authenticated account for which `public.is_store_admin()` is true. They expose no roles or service keys to the app. Private financial tables are not included in customer snapshots.

## RPCs

- `store_admin_query(section text, filters jsonb)`
- `store_admin_mutate(action text, payload jsonb)`

Each mutation requires `request_id` UUID, stable for that exact form submission/retry. Same ID and same payload return the original receipt; altered payload is rejected. Result: `{ok:true,id:<number or text>,action:<action>}` plus relevant `product_id` / `order_id` / `amount`.

## Queries

Common list envelope: `{schema_version:1,items:[],total:0,offset:0,limit:30}`. `limit` is 1–100; `offset` 0–100000. Optional `q` string max150.

| section | filters | item fields |
| --- | --- | --- |
| products | q, filter=`all/active/hidden/low_stock/out_of_stock/expiring/missing_photo`, category | product JSON + `id,price,stock,active,sales,cost_price` (nullable), `reorder_level,expiry_date` (nullable), `version` |
| suppliers | q, active (optional boolean) | `id,name,phone,email,address,active,version` |
| purchases | q, from/to optional, supplier_id optional | `id,supplier_id,supplier,invoice_no,purchase_date,items:[{product_id,name,quantity,unit_cost}],total,paid_total,balance_due,notes,created_at,payments` (latest100) |
| expenses | q, from/to optional, include_voided boolean | `id,category,amount,expense_date,note,voided,void_reason,created_at` |
| orders | q, status, customer_id, from/to optional | baseline order + `customer_id,customer,phone,paid_total,refunded_total,balance_due,delivered_at` (nullable), `refund_due` for cancelled paid orders, `items` enhanced privately with `returned_quantity`, `payments:[],refunds:[]` |
| customers | q | `id,name,email,phone,orders_count,delivered_total,last_order_at` |
| stock_movements | product_id optional, from/to optional | `id,product_id,product,delta,balance,reason,actor,created_at` |
| audit | from/to optional | `id,action,entity_id,summary,actor,created_at` |
| dashboard / reports | from/to inclusive YYYY-MM-DD; defaults last30days in Asia/Dhaka, max366days | shape below |

Dashboard/report shape:

```
{
 schema_version:1, from:"YYYY-MM-DD", to:"YYYY-MM-DD", currency:"BDT",
 metrics:{sales_total,orders_total,delivered_orders,cancelled_orders,pending_orders,
 products_total,active_products,low_stock_count,out_of_stock_count,customers_total,
 stock_value,unknown_stock_cost_count,purchases_total,expenses_total,refunds_total,
 cash_received,cash_refunded,supplier_due,known_cogs,unknown_cost_lines,
 gross_profit:null_or_number,net_result:null_or_number,legacy_delivery_dates},
 statuses:[{status,count}], daily:[{date,sales,orders}],
 top_products:[{product_id,name,quantity,revenue}],
 low_stock:[{id,name,stock,reorder_level}], notes:["..."]
}
```

Sales use delivery date captured after migration; historical delivered orders with unknown delivery date use order creation date and are counted under `legacy_delivery_dates`. Cost snapshots are captured privately for new orders; cancelling a reservation blends that frozen cost back into current available stock; unknown historical buying costs are never invented. Gross/net results are null when the reporting period has unknown costs. Refunds and expenses use their own recorded dates. `cash_received/cash_refunded` are manual ledger records, not payment-gateway confirmation. Inventory is available catalog stock (reserved order units excluded), and supplier due is the current ledger balance; remaining metrics are period totals unless clearly global (catalog/customer/pending counts).

## Mutation payloads (in addition to request_id)

| action | payload |
| --- | --- |
| product.save | `id` 0 for new, `version` required existing; `name,nameBn,description,sku,barcode,category,subcategory,brand,unit,price,old_price,image_url,active,icon,cost_price` nullable, `reorder_level,expiry_date` empty/null allowed; `initial_stock` only for new. Optional `verify_price,verify_stock,verify_photo` booleans clear corresponding seed/reference flags only after admin review. Existing stock is never overwritten by this action. |
| stock.adjust | `product_id,delta` signed nonzero integer, `expected_stock` integer, `reason` (required) |
| supplier.save | `id` 0 new, `version` required existing, `name,phone,email,address,active` |
| purchase.receive | `supplier_id,invoice_no,purchase_date,items:[{product_id,quantity,unit_cost}],paid_amount,method,reference,notes` ; 1–50 unique products, price per store pack; stock receipt and cost update atomic |
| purchase.payment | `purchase_id,amount,method,reference,note` ; amount no greater than due |
| expense.save | `category,amount,expense_date,note` ; append-only expense |
| expense.void | `id,reason` ; preserves original record |
| order.payment | `order_id,amount,method,reference,note` ; received cash record, no greater than unpaid original order amount, cancelled orders prohibited |
| order.refund | `order_id,items:[{product_id,quantity}],restock` boolean, `reason,method,reference` ; delivered orders use quantity and recorded-paid-balance checks; sold prices determine amount. Cancelled orders use `items:[]` and `restock:false` to refund all remaining recorded cash without returning stock twice |
| order.status | `id,status,reason` ; existing valid state transitions retained |
| category.save | `id` stable slug (empty new auto-generates), `name,parent_id,icon` ; only main/subcategory hierarchy |
| category.delete | `id` ; only unused leaf category |
| settings.save | `shop_name,support_email,support_phone,address,opening_hours,delivery_note` ; existing extra settings retained |
| banner.save / banner.delete | same legacy banner payload, via admin wrapper with request_id |

Payment method values: `CASH,BKASH,NAGAD,BANK,CARD,OTHER`. The API records bookkeeping only; it does not move money.

Manual stock adjustments (including damage or shrinkage) change quantity but do not automatically create a monetary write-off expense. The reported net result includes captured cost of sales and recorded operating expenses only. Record an appropriate expense separately when needed. Unpaid receivable-only returns are not supported: a refund must be covered by a previously recorded customer payment.

No permanent product/customer/order deletion. Product visibility and supplier active state preserve historical references. Expiry is a manually maintained product best-before date, not an automatic lot/FEFO ledger. Tax, payroll, payment gateway settlement, and physical POS integrations are outside this migration.

## Validation status

Static parsing with pglast 7.25 passed for all 55 SQL statements and 11 PL/pgSQL function bodies (the remaining serializer function uses SQL). In addition, 20 focused checks passed against isolated PGlite 0.3.14 PostgreSQL fixtures: migration rerun, query sections, access denial, private-cost isolation, unchanged customer checkout, retry/invoice/version guards, purchase and supplier payments, paid cancellation with weighted-cost restoration, partial refunds, report amounts, expense void and stock history. See `ADMIN-VALIDATION.json` for the exact results and migration hash.

This is not live Supabase/PostgREST/Auth/Storage verification, Android compilation, or a multi-session concurrency test. No live migration was applied. Check device behavior, real service integration and stock concurrency after manual deployment.
