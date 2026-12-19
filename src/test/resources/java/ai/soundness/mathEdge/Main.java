public class Main {
    public static void main(String[] args) {
        if(Math.abs(Integer.MIN_VALUE)<0){
            System.out.println("MARK1");
        }
        if(Math.round(-2.5)==-2){
            System.out.println("MARK2");
        }
        if(Math.floorMod(-1,3)==2){
            System.out.println("MARK3");
        }
        if(Math.min(-0.0,0.0)==0){
            System.out.println("MARK4");
        }
    }
}
