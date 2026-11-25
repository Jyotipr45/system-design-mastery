package com.jyoti.sdm.lld.payment;

import java.util.Set;

/** Our interface. Each external PSP gets an Adapter implementing it. */
interface PaymentProvider {
    String name();
    Set<PaymentMethod> supports();
    ProviderResponse charge(long amountPaise, String currency, String instrument, String idempotencyKey);
    ProviderResponse refund(String providerRef, long amountPaise);
}

/** Pretend SDK for "Razorpay-like" provider: takes rupees as double and returns a map-ish string. */
class FakeRazorpaySdk {
    String capture(double rupees, String vpaOrCard) { return vpaOrCard.contains("fail") ? "status=declined" : "status=captured;id=pay_" + (int) (rupees * 100); }
}
class RazorpayAdapter implements PaymentProvider {
    private final FakeRazorpaySdk sdk = new FakeRazorpaySdk();
    public String name() { return "razorpay"; }
    public Set<PaymentMethod> supports() { return Set.of(PaymentMethod.UPI, PaymentMethod.CARD); }
    public ProviderResponse charge(long paise, String cur, String instrument, String key) {
        String r = sdk.capture(paise / 100.0, instrument);
        return r.startsWith("status=captured") ? new ProviderResponse(true, r.substring(r.indexOf("id=") + 3), null) : new ProviderResponse(false, null, "declined by bank");
    }
    public ProviderResponse refund(String ref, long paise) { return new ProviderResponse(true, "rfnd_" + ref, null); }
}

/** Second provider that is flaky, to demonstrate failover. */
class FlakyCardProvider implements PaymentProvider {
    public String name() { return "flakycard"; }
    public Set<PaymentMethod> supports() { return Set.of(PaymentMethod.CARD, PaymentMethod.NETBANKING); }
    public ProviderResponse charge(long paise, String cur, String instrument, String key) { return new ProviderResponse(false, null, "gateway timeout"); }
    public ProviderResponse refund(String ref, long paise) { return new ProviderResponse(false, null, "unsupported"); }
}
