public class Main {
    static int f(String[] a){
        for(String s:a){
            return 5;
        }
        return 0;
    }
    public static void main(String[] args) {
        int r=f(args);
        if(r==5){
            System.out.println("MARK1");
        }
        if(r==0){
            System.out.println("MARK2");
        }
    }
}
