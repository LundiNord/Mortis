public class Main {
    static int f(int a){
        return 1;
    }
    static int f(double a){
        return 2;
    }
    static int f(Object a){
        return 3;
    }
    public static void main(String[] args) {
        if(f(1)==1){
            System.out.println("MARK1");
        }
        if(f(1.0)==2){
            System.out.println("MARK2");
        }
        if(f("x")==3){
            System.out.println("MARK3");
        }
    }
}
