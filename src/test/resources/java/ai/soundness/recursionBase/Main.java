public class Main {
    static void r(int k){
        if(k<=0){
            System.out.println("MARK1");
            return;
        }
        r(k-1);
    }
    public static void main(String[] args) {
        r(3);
    }
}
