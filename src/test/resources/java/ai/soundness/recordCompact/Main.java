public class Main {
    public static void main(String[] args) {
        R a=new R(-1);
        if(a.x()==-1){
            System.out.println("MARK1");
        }
        if(R.made==1){
            System.out.println("MARK2");
        }
        if(new R(4).twice()==8){
            System.out.println("MARK3");
        }
    }
}
record R(int x){static int made; R{
        made++;
    } int twice(){return x*2;}}
