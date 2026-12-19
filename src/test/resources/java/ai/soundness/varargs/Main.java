public class Main {
    static int c(int... x){
        return x.length;
    }
    public static void main(String[] args) {
        if(c(1,2)==2){
            System.out.println("MARK1");
        }
        if(c()==0){
            System.out.println("MARK2");
        }
        if(c(7)==1){
            System.out.println("MARK3");
        }
    }
}
