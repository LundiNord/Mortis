public class Main {
    static int[] memo=new int[10];
    static int fib(int n){
        if(n<2){
            return n;
        }
        if(memo[n]!=0){
            System.out.println("MARK1");
            return memo[n];
        }
        memo[n]=fib(n-1)+fib(n-2);
        return memo[n];
    }
    public static void main(String[] args) {
        if(fib(8)==21){
            System.out.println("MARK2");
        }
    }
}
