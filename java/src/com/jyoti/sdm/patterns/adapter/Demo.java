package com.jyoti.sdm.patterns.adapter;

import java.util.List;

/** OUR interface: what our checkout code expects. Amounts in paise, clean result. */
interface PaymentGateway {
    PaymentResult charge(String orderId, long amountPaise);
}
record PaymentResult(boolean success, String reference) {}

/* ---- Third party SDKs we cannot change, each with its own weird API ---- */
class RazorpayClient {
    // (third-party SDK we cannot change: it wants RUPEES as a double, a design we would never choose ourselves)
    String createPayment(double amountInRupees, String receipt) { return "rzp_" + receipt + "_" + amountInRupees; }
}
class LegacyBankApi {
    int debit(String accountRef, long amountMinor, String narration) { return amountMinor > 0 ? 0 : 99; }   // 0 = success code
}

/* ---- Adapters: translate our interface into theirs ---- */
class RazorpayAdapter implements PaymentGateway {
    private final RazorpayClient client;                       // object adapter: composition
    RazorpayAdapter(RazorpayClient c) { this.client = c; }
    public PaymentResult charge(String orderId, long paise) {
        String id = client.createPayment(paise / 100.0, orderId);   // unit conversion lives here
        return new PaymentResult(true, id);
    }
}
class LegacyBankAdapter implements PaymentGateway {
    private final LegacyBankApi api; private final String account;
    LegacyBankAdapter(LegacyBankApi api, String account) { this.api = api; this.account = account; }
    public PaymentResult charge(String orderId, long paise) {
        int code = api.debit(account, paise, "ORDER " + orderId);
        return new PaymentResult(code == 0, code == 0 ? "BANK-" + orderId : "ERR-" + code);  // error code translation
    }
}

class CheckoutService {
    private final PaymentGateway gateway;                      // knows nothing about Razorpay or the bank
    CheckoutService(PaymentGateway g) { gateway = g; }
    String checkout(String orderId, long paise) {
        PaymentResult r = gateway.charge(orderId, paise);
        return (r.success() ? "PAID " : "FAILED ") + r.reference();
    }
}

public class Demo {
    public static void main(String[] args) {
        List<PaymentGateway> gateways = List.of(new RazorpayAdapter(new RazorpayClient()), new LegacyBankAdapter(new LegacyBankApi(), "ACC-77"));
        for (PaymentGateway g : gateways)
            System.out.println(g.getClass().getSimpleName() + " -> " + new CheckoutService(g).checkout("ORD-9", 2_49_900));   // 2_49_900 paise = Rs. 2,499.00
    }
}
