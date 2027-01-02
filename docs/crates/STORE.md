# Setting up the web store

Players buy gems on a web page and spend them in `/shop`. FairyCraft never sees a card number: the store takes the payment and then runs one command on our server.

Nothing here has been tried with a real store yet. Section 4 is the test.

## 1. Which store

| | PayNow | Tebex |
|---|---|---|
| Server mod for 1.21.1 | NeoForge and Fabric | Fabric. Its NeoForge mod starts at Minecraft 26.1, so for us only the older RCON way is left there |
| Cost on the free plan | 3.5% plus the payment method's own fee, up to $2,000 of sales a month | 5% plus the payment method's own fee |
| Sales tax and chargebacks | Handled by them, as the seller | Handled by them, as the seller |

**Our server runs NeoForge (Brad, Dec 26 2026), so use PayNow.** On Fabric either would work. Checked in December 2026: look at both price pages again before you sign up.

The account belongs to whoever gets the money. They must be 18 or older, and need a photo ID, a tax number and a bank account or PayPal. A parent or guardian can own it for somebody younger. Evan should agree first, since the server and the mod are his too.

## 2. Make the store

1. Register at [paynow.gg](https://paynow.gg) and create a store: name, address (`something.paynow.store`, which can't change later without breaking every link), support email, currency, and a description of at least 60 characters.
2. Start the payout account and the identity check now. Approval takes time, and the store can't open without them.
3. Make the products. Name them after exactly what arrives. Our prices are at 100 gems to $1:

   | Product | Price |
   |---|---|
   | 500 Gems | $5 |
   | 1,000 Gems | $10 |
   | 2,000 Gems | $20 |

   Say in each description: "Gems are added to your account on the FairyCraft server within a few minutes. Spend them with /shop. They can't be traded or turned back into money. Nothing they buy helps in fights with players."
4. Give each product these commands, without a slash, and change 500 to the product's own number:

   | When | Command |
   |---|---|
   | On Purchase | `gems give {customer.minecraft.uuid} 500 {order.line_id}` |
   | On Refund | `gems refund {order.line_id}` |
   | On Chargeback | `gems refund {order.line_id}` |

   Leave "Execute when online" **off**. Gems are kept for players who are away.
5. Limit each product to one per order if the store lets you. We don't know yet whether two of the same product share a line ID. If they do, only the first is paid out (see section 4).
6. Put this in the footer: "NOT AN OFFICIAL MINECRAFT SERVICE. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT." Also link PayNow's Terms, Privacy Policy and Buyer Agreement, which their review looks for.

Use only our own pictures. No anime art, characters or logos in a shop that takes money.

## 3. Connect the server

1. In the store: **Integrations → Game Servers → Create Game Server**. Name it, tick **Enabled**, and select all the gem products.
2. Download [PayNow's mod](https://modrinth.com/plugin/paynow) for 1.21.1, the **NeoForge** file (`neoforge-1.0.7` when this was written). Put it in the **server's** `mods` folder and restart. Players don't need it. It only makes outgoing connections, so no port has to be opened.
3. The store shows a command with a token: `paynow link <token>`. Run it in the **server console**. The token is a password: never paste it in Discord. The store should now show the server as Online.
4. Put the store's address in `config/arcaneguilds-store.json`:

   ```json
   {"url": "https://something.paynow.store"}
   ```

5. Run `/gems reload`. `/shop` now has a **Get gems** button. It only accepts `https://` addresses.

## 4. Test it

First without any store, in the server console:

```
gems give <your name> 500 test1
gems give <your name> 500 test1
gems refund test1
```

The first adds 500, the second is refused because that order was already paid, and the third takes them back.

Then with the store:

1. Buy with a product that costs 0, or with a 100% coupon. Gems should arrive within a few minutes. The order's timeline shows whether the command ran.
2. Do it once more while you are **not** on the server.
3. Do it with a quantity of 2, if the store allows that. If only one lot arrives, set the limit to one per order.
4. Refund one in the store. The gems should go away again.
5. Submit the store for review, and enable live mode once it is approved. Buy one product with real money yourself before you tell anyone.

## When something goes wrong

- **Gems didn't arrive.** Look at the order's timeline. If the command ran, search the server log for `Gems:`, which says why it did nothing. You can press resend: an order never pays twice.
- **Someone asks what they bought.** They can type `/gems history`. Staff at level 4 have `/gems log <player>`.
- **A refund after the gems were spent.** The balance goes below zero, and they can't buy anything until it is paid back. What they bought stays.
- **Unlinked after moving the server.** Run the link command again.

## Rules to keep to

Mojang allows selling things on a server under its [usage guidelines](https://www.minecraft.net/en-us/usage-guidelines), as long as they give no competitive advantage and don't spoil the game for others. In-game currency can't be cashed out or traded, must not look like Minecoins, and buyers must be able to see what they bought.

- Gems can't be traded, sold in `/ah` or turned into Jewel. No keys are sold for gems, and nothing in `/shop` is random.
- **The Wayfarer's Lacrima is not for sale.** It makes monster fights and exploring easier, and the guidelines forbid selling an advantage. `/gems lacrima on` puts it back in the shop, at the owner's own risk. Whoever has one keeps it.
- **Capes are never sold**, not for gems and not for money: the guidelines forbid it.
- **Before people join, they have to be able to read what is sold and for how much**, and a buyer must be able to see their purchase history online. Put the price list on the store page and link it from Discord and the wiki.
