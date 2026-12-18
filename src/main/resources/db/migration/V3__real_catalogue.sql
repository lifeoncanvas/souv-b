-- Replaces the placeholder souvenir catalogue with the real product range
-- (supplier purchase list "Peju_Moni_list.pdf", Foshan HKBM Limited, 22 items).
--
-- Prices are the supplier's EXW unit cost in USD, entered as placeholders: set selling prices in
-- Admin -> Products. Stock is the purchase quantity (100 each). Pictures come from the storefront's
-- src/assets/products/<slug>.jpg, so no product_images rows are stored.

-- Past orders keep their product name, price and picture; they just stop linking to the removed products.
update order_items set product_id = null where product_id is not null;

delete from cart_items;
delete from wishlist_items;
delete from reviews;
delete from product_images;
delete from product_personalisation;
delete from product_categories;
delete from products;
delete from categories;

insert into categories (name, slug, description, image_url, sort_order, featured, created_at, updated_at)
values ('Audio', 'audio', 'Portable speakers for home, travel and the outdoors.', null, 1, true, current_timestamp, current_timestamp);
insert into categories (name, slug, description, image_url, sort_order, featured, created_at, updated_at)
values ('Home & Kitchen', 'home-kitchen', 'Kettles, irons, diffusers and cleaners for everyday living.', null, 2, true, current_timestamp, current_timestamp);
insert into categories (name, slug, description, image_url, sort_order, featured, created_at, updated_at)
values ('Phone & Car Accessories', 'phone-car', 'Power banks, phone holders and in-car chargers.', null, 3, true, current_timestamp, current_timestamp);
insert into categories (name, slug, description, image_url, sort_order, featured, created_at, updated_at)
values ('Gadgets & Lifestyle', 'gadgets-lifestyle', 'Statement gadgets, bling accessories and cameras.', null, 4, true, current_timestamp, current_timestamp);
insert into categories (name, slug, description, image_url, sort_order, featured, created_at, updated_at)
values ('Kids', 'kids', 'Fun backpacks and accessories for children.', null, 5, true, current_timestamp, current_timestamp);

-- 1. Portable Speaker 3-inch
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Portable Speaker 3-inch', 'portable-speaker-3-inch', 'Compact portable speaker with a 3-inch driver and carry handle.',
    'A compact portable speaker in a black fabric finish, fitted with a 3-inch driver and a built-in carry handle.',
    'Size: 3 inch
Colour: Black', 11.70, null, 100,
    0, true, true, true, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'portable-speaker-3-inch' and c.slug = 'audio';

-- 2. Mini Cylinder Speaker
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Mini Cylinder Speaker', 'mini-cylinder-speaker', 'Small cylinder speaker with an RGB light strip.',
    'A small cylinder-shaped portable speaker with a fabric grille and side light strip.',
    'Size: 12 x 8.8 x 10.5 cm
Colour: Black', 4.00, null, 100,
    0, true, false, false, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'mini-cylinder-speaker' and c.slug = 'audio';

-- 3. Pocket Speaker with Strap
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Pocket Speaker with Strap', 'pocket-speaker-with-strap', 'Palm-sized speaker with a carry strap.',
    'A palm-sized rectangular portable speaker with a fabric finish and a carry strap.',
    'Size: 9.5 x 4.3 x 7.5 cm
Colour: Black', 4.80, null, 100,
    0, true, false, false, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'pocket-speaker-with-strap' and c.slug = 'audio';

-- 4. Tube Speaker with Strap
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Tube Speaker with Strap', 'tube-speaker-with-strap', 'Tube-shaped speaker with a carry strap.',
    'A tube-shaped portable speaker with top controls and a carry strap.',
    'Size: 23 x 9.6 x 9.6 cm
Colour: Black', 9.50, null, 100,
    0, true, true, false, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'tube-speaker-with-strap' and c.slug = 'audio';

-- 5. Handheld Steam Iron Purple
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Handheld Steam Iron Purple', 'handheld-steam-iron-purple', 'Upright handheld steam iron with stand.',
    'A handheld garment steamer and iron with a charging stand, supplied with a heat-resistant glove.',
    'Size: 28 x 11 x 11.5 cm
Colour: Purple', 14.20, null, 100,
    0, true, true, true, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'handheld-steam-iron-purple' and c.slug = 'home-kitchen';

-- 6. Handheld Steam Iron Cream
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Handheld Steam Iron Cream', 'handheld-steam-iron-cream', 'Compact handheld steam iron.',
    'A compact handheld steam iron in a cream finish, supplied boxed.',
    'Size: 28 x 11 x 11.5 cm
Colour: Cream', 12.10, null, 100,
    0, true, false, true, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'handheld-steam-iron-cream' and c.slug = 'home-kitchen';

-- 7. Volcano Aroma Diffuser Wood
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Volcano Aroma Diffuser Wood', 'volcano-aroma-diffuser-wood', 'Volcano-style mist diffuser with flame light effect.',
    'An aroma diffuser shaped like a volcano, with a flame-coloured light effect and a wood-grain base.',
    'Size: 11.6 x 11.6 x 10.2 cm
Colour: Wood', 3.90, null, 100,
    0, true, true, true, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'volcano-aroma-diffuser-wood' and c.slug = 'home-kitchen';

-- 8. Smart Aroma Diffuser White
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Smart Aroma Diffuser White', 'smart-aroma-diffuser-white', 'Large diffuser with digital display and colour light.',
    'A large aroma diffuser with a digital display and colour-changing light panel.',
    'Size: 24.5 x 17.5 x 30 cm
Colour: White', 28.50, null, 100,
    0, true, false, false, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'smart-aroma-diffuser-white' and c.slug = 'home-kitchen';

-- 9. Vacuum Flask Bottle
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Vacuum Flask Bottle', 'vacuum-flask-bottle', 'Insulated flask bottle in assorted colours.',
    'An insulated stainless-steel flask bottle, available in assorted colours.',
    'Size: 22.2 x 6.5 cm
Colour: Assorted', 3.20, null, 100,
    0, true, false, false, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'vacuum-flask-bottle' and c.slug = 'home-kitchen';

-- 10. Folding Phone Holder Grey
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Folding Phone Holder Grey', 'folding-phone-holder-grey', 'Foldable tripod-style phone stand.',
    'A foldable tripod-style phone holder that packs down small.',
    'Size: 19 x 6 x 2.5 cm
Colour: Grey', 3.60, null, 100,
    0, true, false, false, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'folding-phone-holder-grey' and c.slug = 'phone-car';

-- 11. Magnetic Power Bank Black
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Magnetic Power Bank Black', 'magnetic-power-bank-black', 'Slim magnetic wireless power bank.',
    'A slim magnetic power bank that attaches to the back of a compatible phone.',
    'Size: 6.7 x 10.5 x 1 cm
Colour: Black', 12.80, null, 100,
    0, true, true, true, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'magnetic-power-bank-black' and c.slug = 'phone-car';

-- 12. Portable Spot Cleaner
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Portable Spot Cleaner', 'portable-spot-cleaner', 'Portable spot cleaner with hose and brush head.',
    'A portable spot cleaner with a hose and brush attachment for carpets, upholstery and car seats.',
    'Size: Not specified
Colour: Black', 80.00, null, 100,
    0, true, true, false, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'portable-spot-cleaner' and c.slug = 'home-kitchen';

-- 13. Electric Kettle 2.5 L Red
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Electric Kettle 2.5 L Red', 'electric-kettle-2-5-l-red', '2.5-litre electric kettle in red.',
    'A 2.5-litre electric kettle with a double-wall body in red.',
    'Size: 2.5 L
Colour: Red', 15.00, null, 100,
    0, true, true, true, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'electric-kettle-2-5-l-red' and c.slug = 'home-kitchen';

-- 14. Window Glass Cleaner Grey
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Window Glass Cleaner Grey', 'window-glass-cleaner-grey', 'Automatic window glass cleaner.',
    'An automatic glass cleaner for windows and glass surfaces, supplied with power cable.',
    'Size: 23 x 23 x 10 cm
Colour: Grey', 77.80, null, 100,
    0, true, false, false, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'window-glass-cleaner-grey' and c.slug = 'home-kitchen';

-- 15. Wireless Car Charger Holder
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Wireless Car Charger Holder', 'wireless-car-charger-holder', 'Car phone mount with wireless charging.',
    'A car phone holder with wireless charging and light accents.',
    'Size: 9 x 7 x 4 cm
Colour: Black', 6.90, null, 100,
    0, true, true, false, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'wireless-car-charger-holder' and c.slug = 'phone-car';

-- 16. Mini Magnetic Power Bank
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Mini Magnetic Power Bank', 'mini-magnetic-power-bank', 'Compact magnetic power bank.',
    'A compact magnetic power bank in black.',
    'Size: 9.5 x 6.4 x 1.4 cm
Colour: Black', 3.90, null, 100,
    0, true, false, false, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'mini-magnetic-power-bank' and c.slug = 'phone-car';

-- 17. Lint Remover
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Lint Remover', 'lint-remover', 'Rechargeable lint remover with digital display.',
    'A lint remover for clothes and fabrics, with a digital display.',
    'Size: 7 x 7 x 14.5 cm
Colour: Black', 2.50, null, 100,
    0, true, false, true, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'lint-remover' and c.slug = 'home-kitchen';

-- 18. Diamond Bling Bottle
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Diamond Bling Bottle', 'diamond-bling-bottle', 'Rhinestone-covered bottle with pearl strap.',
    'A bottle covered in rhinestones, with a pearl carry strap.',
    'Size: 8 x 8 x 14.5 cm
Colour: Assorted', 5.90, null, 100,
    0, true, true, false, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'diamond-bling-bottle' and c.slug = 'gadgets-lifestyle';

-- 19. Diamond Mini Fan
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Diamond Mini Fan', 'diamond-mini-fan', 'Rhinestone handheld mini fan.',
    'A handheld mini fan with a rhinestone finish.',
    'Size: 3.8 x 4.4 x 9.8 cm
Colour: Assorted', 4.90, null, 100,
    0, true, false, false, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'diamond-mini-fan' and c.slug = 'gadgets-lifestyle';

-- 20. Handheld Gimbal Pocket Camera
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Handheld Gimbal Pocket Camera', 'handheld-gimbal-pocket-camera', 'Pocket camera on a handheld gimbal.',
    'A pocket camera on a handheld stabilising gimbal, supplied with accessories.',
    'Size: Not specified
Colour: Assorted', 50.00, null, 100,
    0, true, true, false, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'handheld-gimbal-pocket-camera' and c.slug = 'gadgets-lifestyle';

-- 21. Kids Cartoon Backpack
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Kids Cartoon Backpack', 'kids-cartoon-backpack', 'Children''s backpack with cartoon badges.',
    'A children''s backpack decorated with cartoon badges.',
    'Size: 34 x 25 x 20 cm
Colour: Assorted', 4.90, null, 100,
    0, true, false, false, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'kids-cartoon-backpack' and c.slug = 'kids';

-- 22. Kids Sunglasses
insert into products (name, slug, short_description, description, specifications, price, compare_at_price, stock,
    sold_count, active, featured, bestseller, new_arrival, version, created_at, updated_at)
values ('Kids Sunglasses', 'kids-sunglasses', 'Fun children''s sunglasses with ears.',
    'Playful children''s sunglasses with round lenses and ear details.',
    'Size: 17 x 8 x 8 cm
Colour: Assorted', 2.40, null, 100,
    0, true, false, false, true, 0, current_timestamp, current_timestamp);
insert into product_categories (product_id, category_id)
select p.id, c.id from products p, categories c where p.slug = 'kids-sunglasses' and c.slug = 'kids';
