public class Main {
    public static void main(String[] args) {
        int a=6;
        if((a&3)==2){
            System.out.println("MARK1");
        }
        if((a|1)==7){
            System.out.println("MARK2");
        }
        if((a^5)==3){
            System.out.println("MARK3");
        }
        if(~a==-7){
            System.out.println("MARK4");
        }
        if(1<<33==2){
            System.out.println("MARK5");
        }
        boolean b=true;
        b&=false;
        if(!b){
            System.out.println("MARK6");
        }
        if(true^false){
            System.out.println("MARK7");
        }
    }
}
