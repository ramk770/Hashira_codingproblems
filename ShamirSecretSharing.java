import java.io.FileReader;
import java.math.BigInteger;
import java.util.*;
import org.json.simple.*;
import org.json.simple.parser.JSONParser;

public class ShamirSecretSharing{


    private static BigInteger convertToDecimal(String value, int base) {
        return new BigInteger(value, base);
    }

    /
    private static BigInteger lagrangeInterpolationAtZero(List<int[]> shares, List<BigInteger> yValues, int k) {
        BigInteger secret = BigInteger.ZERO;
        for (int i = 0; i < k; i++) {
            BigInteger xi = BigInteger.valueOf(shares.get(i)[0]);
            BigInteger yi = yValues.get(i);
            BigInteger numerator = BigInteger.ONE;
            BigInteger denominator = BigInteger.ONE;
            for (int j = 0; j < k; j++) {
                if (i == j) continue;
                BigInteger xj = BigInteger.valueOf(shares.get(j)[0]);
                numerator = numerator.multiply(xj.negate()); // (0 - xj)
                denominator = denominator.multiply(xi.subtract(xj)); // (xi - xj)
            }
            BigInteger term = yi.multiply(numerator).divide(denominator);
            secret = secret.add(term);
        }
        return secret;
    }

    
    private static BigInteger evalPolyAtX(List<int[]> shares, List<BigInteger> yValues, int k, int x) {
        BigInteger result = BigInteger.ZERO;
        BigInteger bx = BigInteger.valueOf(x);
        for (int i = 0; i < k; i++) {
            BigInteger xi = BigInteger.valueOf(shares.get(i)[0]);
            BigInteger yi = yValues.get(i);
            BigInteger numerator = BigInteger.ONE;
            BigInteger denominator = BigInteger.ONE;
            for (int j = 0; j < k; j++) {
                if (i == j) continue;
                BigInteger xj = BigInteger.valueOf(shares.get(j)[0]);
                numerator = numerator.multiply(bx.subtract(xj));
                denominator = denominator.multiply(xi.subtract(xj));
            }
            BigInteger term = yi.multiply(numerator).divide(denominator);
            result = result.add(term);
        }
        return result;
    }

    private static void combinations(int n, int k, int start, List<Integer> current, List<List<Integer>> all) {
        if (current.size() == k) {
            all.add(new ArrayList<>(current));
            return;
        }
        for (int i = start; i < n; i++) {
            current.add(i);
            combinations(n, k, i + 1, current, all);
            current.remove(current.size() - 1);
        }
    }

    public static void main(String[] args) {
        try (FileReader reader = new FileReader("input.json")) {
            JSONObject json = (JSONObject) new JSONParser().parse(reader);

            JSONObject keys = (JSONObject) json.get("keys");
            int n = ((Long) keys.get("n")).intValue();
            int k = ((Long) keys.get("k")).intValue();

            Map<Integer, int[]> xMap = new HashMap<>();
            Map<Integer, BigInteger> yMap = new HashMap<>();
            Map<Integer, String> yOriginalMap = new HashMap<>();
            List<Integer> xList = new ArrayList<>();

            for (Object keyObj : json.keySet()) {
                String key = (String) keyObj;
                if (key.equals("keys")) continue;
                int x = Integer.parseInt(key);
                JSONObject shareObj = (JSONObject) json.get(key);
                int base = Integer.parseInt((String) shareObj.get("base"));
                String value = (String) shareObj.get("value");
                BigInteger y = convertToDecimal(value, base);

                xMap.put(x, new int[]{x});
                yMap.put(x, y);
                yOriginalMap.put(x, value);
                xList.add(x);
            }

            Collections.sort(xList);

            List<int[]> shares = new ArrayList<>();
            List<BigInteger> yValues = new ArrayList<>();
            for (int x : xList) {
                shares.add(xMap.get(x));
                yValues.add(yMap.get(x));
            }

            List<List<Integer>> combos = new ArrayList<>();
            combinations(n, k, 0, new ArrayList<>(), combos);

            BigInteger secret = null;
            List<Integer> invalidShares = null;

            outer:
            for (List<Integer> combo : combos) {
                List<int[]> candidateShares = new ArrayList<>();
                List<BigInteger> candidateY = new ArrayList<>();

                for (int idx : combo) {
                    candidateShares.add(shares.get(idx));
                    candidateY.add(yValues.get(idx));
                }

                BigInteger candidateSecret = lagrangeInterpolationAtZero(candidateShares, candidateY, k);

                // Validate all shares
                List<Integer> currentInvalid = new ArrayList<>();
                for (int i = 0; i < n; i++) {
                    int xVal = shares.get(i)[0];
                    BigInteger expectedY = evalPolyAtX(candidateShares, candidateY, k, xVal);
                    if (!expectedY.equals(yValues.get(i))) currentInvalid.add(xVal);
                }

                if (currentInvalid.size() <= n - k) {
                    secret = candidateSecret;
                    invalidShares = currentInvalid;
                    break outer;
                }
            }

            System.out.println("Secret: " + (secret == null ? "No valid secret found" : secret));
            if (invalidShares != null && !invalidShares.isEmpty()) {
                for (int invX : invalidShares) {
                    System.out.println("Invalid share: (" + invX + ", " + yOriginalMap.get(invX) + ")");
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
