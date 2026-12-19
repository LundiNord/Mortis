public class Main {
    public static void main(String[] args) {
        R a=new R(1);
        R b=new R(1);
        if(a.equals(b)){
            System.out.println("MARK1");
        }
        if(a!=b){
            System.out.println("MARK2");
        }
        if(a.x()==1){
            System.out.println("MARK3");
        }
    }
}
record R(int x){}
