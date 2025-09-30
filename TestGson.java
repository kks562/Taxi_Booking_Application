import com.google.gson.Gson;

class TestGson {
    public static void main(String[] args) {
        Gson gson = new Gson();
        int[] numbers = {1, 2, 3, 4, 5};
        String json = gson.toJson(numbers);
        System.out.println("JSON: " + json);
    }
}
