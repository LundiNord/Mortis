public class Main {
    static boolean even(int n){
        if(n==0){
            return true;
        }
        return odd(n-1);
    }
    static boolean odd(int n){
        if(n==0){
            return false;
        }
        return even(n-1);
    }
    public static void main(String[] args) {
        if(even(4)){
            System.out.println("MARK1");
        }
        if(odd(3)){
            System.out.println("MARK2");
        }
    }
}
