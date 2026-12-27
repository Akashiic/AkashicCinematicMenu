// Hand-inked cels. Coordinates in the original camera plane, four samples per pixel.
namespace Eyes {
const int A=1040,B=720,sz=A*B;
struct Ink:vector<U>{
 Ink():vector<U>(sz){}
 void shape(const char*open,const char*closed="",float k=0){
 auto s=cairo_image_surface_create_for_data(data(),2,A,B,A);auto c=cairo_create(s);
 if(!*closed)closed=open;
 auto ch=[](const char*&p){while(*p==' '||*p=='\n')p++;return *p?*p++:0;};
 auto num=[](const char*&p){char*end;float n=strtof(p,&end);if(end==p)abort();p=end;return n;};
 auto n=[&](){return mix(num(open),num(closed),k);};
 while(true){
 char cmd=ch(open),cmd2=ch(closed);if(cmd!=cmd2)abort();if(!cmd)break;
 if(cmd=='Z'){cairo_close_path(c);continue;}
 float x=n(),y=n();
 if(cmd=='M')cairo_move_to(c,x,y);else if(cmd=='L')cairo_line_to(c,x,y);else if(cmd=='C'){float a=n(),b=n(),u=n(),v=n();cairo_curve_to(c,x,y,a,b,u,v);}else abort();
 }
 cairo_fill(c);cairo_destroy(c);cairo_surface_destroy(s);
 }
 void blur(int r,int iter=3){
 Ink v;
 for(int k=0;k<iter;k++)for(int d:{1,A}){
 int range=r*d;int sum=0;
 for(int i=0;i<2*range;i+=d)sum+=(*this)[i];
 if(d==1)for(int i=range;i<sz-range;i++){
 sum+=(*this)[i+range];v[i]=(sum+r)/(2*r+1);sum-=(*this)[i-range];}
 else{
 int sums[A]={};for(int i=0;i<2*range;i++)sums[i%A]+=(*this)[i];
 for(int i=range;i<sz-range;i++){int&val=sums[i%A];val+=(*this)[i+range];v[i]=(val+r)/(2*r+1);val-=(*this)[i-range];}
 }
 swap(v);
 }
 }
 float at(int i)const{return (*this)[i]/255.f;}
};
Ink clear,aperture,lash,fold,lower,gloss;
vector<RGB> blank(sz),cel(sz);
void setup(){
 // Outline follows the hair shadow and the nose. Keep blush texture in the cheeks.
 clear.shape(R"(
 M 124 457 L 150 396 L 179 394 L 197 397 L 218 407 L 244 395 L 294 385 L 329 413
 L 383 458 L 423 496 L 477 526 L 425 522 L 433 583
 C 340 593 290 677 222 665 L 177 620 L 97 602 L 144 577 L 117 532 Z
 M 582 400 L 574 328 L 622 276 L 664 247 L 688 220 L 752 228 L 789 205 L 827 239
 L 866 235 L 887 206 L 904 239 L 888 265 L 934 242 L 961 233 L 944 283 L 1004 283
 L 949 348 L 916 401 L 871 446 C 789 429 735 461 661 477 L 624 433 Z
 )"); clear.blur(7);
 for(int y=160;y<690;y++)for(int x=65;x<1018;x++){
 int i=y*A+x;if(clear[i]==0)continue;
 bool r=x>520; float u=r?x-769:x-308;
 float v=r?y-359+u*.268:y-556+u*.35;
 float outside=r?u:-u;
 C base=mix(C{255,194,178},C{255,160,144},ss(-90,72,v));
 base=mix(base,C{254,136,122},.69f*gauss(outside-55,v-52,137,60));
 base=base+C{3,11,11}*gauss(u+12,v+48,100,47);
 // parallel warm blush marks continue from lower lid onto cheek
 float stripes=powf(.5+.5*cosf((x+y*.335)*.50),4);
 base=mix(base,C{211,76,61},stripes*.26f*ss(21,99,v)*ss(-87,44,outside));
 float tint=ss(43,161,outside)*ss(83,-70,v);
 base=mix(base,C{191,76,54},.55f*tint);
 if(r){
 float s=ss(771,802,x-.56f*(y-255));
 base=mix(base,C{222,108,78},s*.86f);
 base=mix(base,C{83,34,34},ss(809,881,x-.53f*(y-233))*.84f);
 base=mix(base,C{63,24,33},ss(900,936,x+(y-351)*.21f));
 if(y<265)base=mix(base,C{69,26,36},ss(270,224,y)*ss(745,860,x));
 }else{
 base=mix(base,C{232,108,83},ss(245,144,x)*.85f);
 base=mix(base,C{91,39,39},ss(170,131,x-.25f*(y-532)));
 base=mix(base,C{110,41,27},ss(303,356,x-.86f*(y-421))*.87f);
 }
 blank[i]=out(base);
 }
}
void draw(float b,float t){
 aperture.assign(sz,0);lash.assign(sz,0);fold.assign(sz,0);lower.assign(sz,0);gloss.assign(sz,0);
 // The aperture closes on a single shared curve. Irises stay planted behind it.
 aperture.shape(
 "M 203 582 C 214 493 346 429 424 512 C 424 528 423 550 416 570 C 356 585 296 632 249 630 C 227 623 210 602 203 582 Z",
 "M 189 603 C 250 554 339 512 419 554 C 409 549 399 545 388 542 C 354 532 314 540 279 552 C 241 566 212 586 189 603 Z",b);
 aperture.shape(
 "M 617 403 C 692 281 794 283 908 333 C 902 394 874 418 816 426 C 742 438 709 441 669 460 C 647 448 626 431 617 403 Z",
 "M 659 439 C 711 374 813 347 915 375 C 880 365 850 363 814 364 C 775 366 731 381 701 400 C 682 412 669 426 659 439 Z",b);
 // dark upper lid, lash fan, and the fine secondary strokes
 lash.shape("M 469 520 C 382 478 353 421 219 475 C 195 484 177 494 141 469 C 153 489 165 499 184 506 C 162 521 147 535 124 526 C 138 548 153 548 172 546 C 158 585 129 599 94 591 C 123 622 180 616 207 589 C 216 491 361 437 426 505 C 440 512 456 520 469 520 Z","M 424 559 C 357 492 281 532 229 555 C 204 564 183 572 161 557 C 166 573 179 578 191 581 C 160 601 148 595 131 589 C 146 606 160 611 179 607 C 166 615 151 619 136 618 C 156 629 183 617 207 601 C 260 566 337 517 402 550 C 411 553 419 557 424 559 Z",b);
lash.shape("M 218 497 C 215 459 195 450 181 408 C 211 450 230 457 258 479 Z","M 238 570 C 220 562 211 554 200 534 C 223 549 245 556 275 551 Z",b);
lash.shape("M 307 468 C 308 448 293 441 285 428 C 300 437 325 450 354 466 Z","M 304 543 C 296 535 287 532 281 520 C 305 530 319 529 328 533 Z",b);
 lash.shape("M 604 414 C 638 346 691 268 785 262 C 858 258 893 293 953 240 C 943 269 930 282 911 297 C 946 304 972 301 993 285 C 967 330 946 336 900 335 C 788 288 712 300 646 376 C 629 392 618 408 604 414 Z","M 654 447 C 679 389 790 327 856 347 C 908 359 933 350 951 330 C 948 349 940 357 922 365 C 944 369 956 367 970 361 C 950 389 922 384 894 374 C 821 354 725 380 677 425 C 666 433 662 441 654 447 Z",b);
lash.shape("M 642 361 C 649 341 644 334 631 314 C 648 329 663 325 680 316 Z","M 693 404 C 695 397 694 394 691 387 C 699 394 708 392 716 388 Z",b);
lash.shape("M 722 299 C 702 292 699 275 695 251 C 708 278 726 279 750 280 Z","M 763 365 C 751 363 744 358 741 348 C 750 356 780 350 789 350 Z",b);
lash.shape("M 752 276 C 770 258 788 247 798 210 C 799 251 793 268 786 277 Z","M 813 350 C 838 346 848 344 860 322 C 854 348 845 351 839 357 Z",b);
lash.shape("M 818 272 C 842 261 870 242 885 211 C 879 254 867 266 850 280 Z","M 869 358 C 893 351 907 348 918 329 C 916 348 906 358 894 362 Z",b);
 // Fine highlights inside the upper lashes
 gloss.shape("M 162 581 C 189 484 302 439 374 470 C 286 454 201 516 162 581 Z M 656 341 C 733 238 819 278 894 296 C 794 284 735 251 656 341 Z",
 "M 196 590 C 238 542 309 508 378 534 C 312 524 253 558 196 590 Z M 722 377 C 788 330 856 354 931 365 C 854 365 788 336 722 377 Z",b);
 fold.shape(
 "M 170 482 C 215 405 292 393 342 416 C 285 402 228 422 170 482 Z M 589 345 C 632 254 721 246 775 247 C 690 257 638 279 589 345 Z",
 "M 192 533 C 222 482 298 450 360 476 C 295 459 228 491 192 533 Z M 642 374 C 685 302 789 286 843 308 C 767 294 692 321 642 374 Z",b);
 lower.shape(
 "M 209 595 C 227 619 236 622 249 627 C 296 629 355 582 416 569 C 361 590 302 633 249 634 C 221 630 217 614 209 595 Z M 312 612 L 288 644 L 301 615 Z M 277 621 L 251 655 L 262 625 Z M 702 445 C 742 435 772 431 816 423 C 874 415 902 394 908 333 C 902 399 874 423 816 429 C 779 433 732 440 702 445 Z M 813 423 L 846 440 L 829 421 Z M 845 417 L 880 427 L 860 413 Z",
 "M 207 592 C 232 573 259 558 279 551 C 314 540 354 532 388 542 C 357 535 320 544 279 554 C 257 565 217 588 207 592 Z M 292 545 L 276 566 L 283 548 Z M 273 552 L 260 571 L 263 555 Z M 701 400 C 731 381 775 366 814 364 C 850 363 880 365 915 375 C 880 366 850 364 814 365 C 775 368 731 384 701 400 Z M 811 367 L 824 377 L 818 367 Z M 844 365 L 860 374 L 855 365 Z",b);
 lash.blur(1,2);gloss.blur(2);fold.blur(2);lower.blur(1,2);aperture.blur(1,2);
 Ink shadow=lash,crease=fold;shadow.blur(10);crease.blur(9);
 float amount=ss(.002,.225,b);
 for(int y=170;y<690;y++)for(int x=72;x<1010;x++){
 int i=y*A+x;
 
 float u=x- (x<506?335:762),v=y-(x<506?542:378);
 float r=gauss(u,v,86,77);
 C original=sample<C>(art,1136+x*.25,200+y*.25);
 C iris=original+C{26,17,6}*r;
 float opening=aperture.at(i)*ss(.989,.905,b);
 iris=mix(iris,C{85,19,28},ss(.39,.97,b)*.64f);
 float zone=clear.at(i);
 C base=blank[i];
 base=base+C{6,10,9}*(gauss(u+15,v+18,72,27)*b);
 C c=mix(original,mix(base,iris,opening),zone);
 c=mix(c,C{177,54,37},zone*crease.at(i)*.32f);
 c=mix(c,C{154,49,31},zone*fold.at(i)*(.75f-.34f*b));
 c=mix(c,C{101,22,23},zone*lower.at(i)*ss(.94,.58,b)*.88f);
 float sh=shadow.at(i-9*A-3);
 c=mix(c,C{120,29,32},sh*.59f);
 c=mix(c,C{93,18,21},shadow.at(i)*.36f);
 float warm=gauss(u+10,v,81,106);
 C ink=mix(C{29,8,21},C{105,28,19},.55f*warm+.34f*ss(140,0,x));
 ink=mix(ink,C{186,76,50},gloss.at(i)*.54f);
 c=mix(c,ink,lash.at(i));
 cel[i]=out(mix(iris,c,amount));
 }
}
C over(C c,float X,float Y,float b,float t){
 float x=(X-1136)*4,y=(Y-200)*4;
 if(x<80||y<175||x>1005||y>682)return c;
 float u=x-(x<506?335:762),v=y-(x<506?542:378);
 if(b>.002){
 int i=x,j=y;auto p=j*A+i;
 
 c=mix(mix(C(cel[p]),C(cel[p+1]),x-i),mix(C(cel[p+A]),C(cel[p+A+1]),x-i),y-j);
 }
 float l=.61f+.22f*cosf(2*T*t/10)+.17f*sinf(5*T*t/10);
 float px=u-26*cosf(2*T*t/10),py=v+26-7*sinf(3*T*t/10);
 float k=ss(.43f,.05f,b);
 c=c+C{41,26,6}*(l*gauss(u,v,85,70)*ss(.91,.08,b));
 float light=gauss(px,py,4,4)+gauss(px,py,13,1.6)+gauss(px,py,1.6,15);
 return mix(c,C{255,254,245},sat(light*l*k));
}
}
