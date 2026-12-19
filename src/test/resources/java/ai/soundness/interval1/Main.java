public class Main {
    public static void main(String[] args) {
        int x=0;
        if(args.length>0){
            x=10;
        }
        if(x>0&&x<10){
            System.out.println("MARK9");
        }
        int y=x*x-x;
        if(y==90){
            System.out.println("MARK1");
        }
        if(y==0){
            System.out.println("MARK2");
        }
        if(x%3==1){
            System.out.println("MARK3");
        }
        if(x/4==2){
            System.out.println("MARK4");
        }
        if(-x==-10){
            System.out.println("MARK5");
        }
        if((x&2)==2){
            System.out.println("MARK6");
        }
        if(x>>1==5){
            System.out.println("MARK7");
        }
    }
}
