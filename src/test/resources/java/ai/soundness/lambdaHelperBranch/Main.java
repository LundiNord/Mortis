public class Main {
    static void helper(int k){
        if(k==2){
            System.out.println("MARK1");
        }
        if(k==1){
            System.out.println("MARK2");
        }
    }
    public static void main(String[] args) {
        helper(1);
        Runnable r=()->helper(2);
        r.run();
    }
}
