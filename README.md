# java-pos-swing

Object-oriented Java Swing desktop Point-of-Sale cashier with decoupled cart, discount, tax, and receipt engine.

## Core Domain Classes
- `Product`: Stores SKU, name, category, unit price in cents, and inventory stock count.
- `CartItem`: Pairs a `Product` with a validated positive quantity and line subtotal.
- `DiscountRule`: Evaluates promo codes (`NONE`, `MEMBER5`, `BULK10`, `WELCOME5`) with subtotal thresholds.

## Cart and Receipt Engine
- `PosCart`: Enforces negative-quantity and stock-ceiling guards, computes 8% tax on discounted subtotal, and deducts inventory on checkout.
- `ReceiptWriter`: Loads/saves `data/catalog.txt` and formats aligned plain-text receipts.
